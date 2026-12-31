package com.obscura.storage.forge.client;

import javax.annotation.Nullable;

import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import java.util.List;
import java.util.stream.IntStream;

import com.obscura.storage.menu.WorkshopTerminalMenu;
import com.obscura.storage.StorageMod;
import com.obscura.storage.StorageModClient;
import com.obscura.storage.Content;
import com.obscura.storage.Config;
import com.electronwill.nightconfig.core.io.ParsingException;
import com.electronwill.nightconfig.toml.TomlParser;
import com.obscura.storage.forge.ForgeConfig;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import com.obscura.storage.block.entity.PaintedBlockEntity;
import com.obscura.storage.client.ClientUtil;
import com.obscura.storage.client.DarkMode;
import com.obscura.storage.client.FrameLabelsClient;
import com.obscura.storage.client.ItemLocatorClient;
import com.obscura.storage.item.WirelessTerminal;
import com.obscura.storage.migration.LegacyFiles;
import com.obscura.storage.network.NetworkHandler;
import com.obscura.storage.platform.GameObject;
import com.obscura.storage.screen.ConditionFilterScreen;
import com.obscura.storage.screen.CraftingTerminalScreen;
import com.obscura.storage.screen.WorkshopTerminalScreen;
import com.obscura.storage.screen.DisposalScreen;
import com.obscura.storage.screen.EjectorScreen;
import com.obscura.storage.screen.ExporterScreen;
import com.obscura.storage.screen.ExtractorScreen;
import com.obscura.storage.screen.FilingCabinetScreen;
import com.obscura.storage.screen.InventoryConfiguratorScreen;
import com.obscura.storage.screen.InventoryLinkScreen;
import com.obscura.storage.screen.ItemFilterScreen;
import com.obscura.storage.screen.LevelEmitterScreen;
import com.obscura.storage.screen.StorageTerminalScreen;
import com.obscura.storage.screen.TagItemFilterScreen;
import com.obscura.storage.util.PlayerInvUtil;

public class ForgeModClient {
	public static final Identifier CONFIGURATOR_OVERLAY_ID = Identifier.tryBuild(StorageMod.modid, "configurator_info");

	/** Called from the mod constructor, on the client only. */
	public static void preInit(BusGroup bus) {
		// Key bindings saved under the old names (before v5.0.0). Forge reads the key bindings from
		// options.txt again after mod loading, so the copied lines are picked up this start.
		LegacyFiles.migrateKeyBindings(FMLPaths.GAMEDIR.get().resolve("options.txt"));
		RegisterColorHandlersEvent.Block.BUS.addListener(ForgeModClient::registerColors);
		RegisterKeyMappingsEvent.BUS.addListener(ForgeModClient::initKeybinds);
		ModelEvent.ModifyBakingResult.BUS.addListener(ForgeModClient::bakeModels);
		RegisterEvent.getBus(bus).addListener(ForgeModClient::registerScreens);
		AddGuiOverlayLayersEvent.BUS.addListener(ForgeModClient::registerOverlays);
		AddPackFindersEvent.BUS.addListener(ForgeModClient::addPacks);

		ItemTooltipEvent.BUS.addListener(ForgeModClient::getTooltip);
		TickEvent.ClientTickEvent.Post.BUS.addListener(ForgeModClient::clientTick);
		ClientPlayerNetworkEvent.LoggingIn.BUS.addListener(ForgeModClient::onLogIn);
		ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(ForgeModClient::onLogOut);
		InputEvent.InteractionKeyMappingTriggered.PickBlock.BUS.addListener(ForgeModClient::onPickBlock);
	}

	/** MenuScreens.register is private since 26.4; screens are entries of a client registry. */
	private static void registerScreens(RegisterEvent event) {
		// Posted once per registry, the first ones before the menu types exist
		if (!ClientRegistries.MENU_SCREEN.equals(event.getRegistryKey()))return;
		registerScreen(event, Content.storageTerminalMenu.get(), StorageTerminalScreen::new);
		registerScreen(event, Content.craftingTerminalMenu.get(), CraftingTerminalScreen::new);
		registerScreen(event, WorkshopTerminalMenu.screenType(), WorkshopTerminalScreen::create);
		registerScreen(event, Content.levelEmitterMenu.get(), LevelEmitterScreen::new);
		registerScreen(event, Content.inventoryLink.get(), InventoryLinkScreen::new);
		registerScreen(event, Content.itemFilterMenu.get(), ItemFilterScreen::new);
		registerScreen(event, Content.tagItemFilterMenu.get(), TagItemFilterScreen::new);
		registerScreen(event, Content.conditionFilterMenu.get(), ConditionFilterScreen::new);
		registerScreen(event, Content.invConfigMenu.get(), InventoryConfiguratorScreen::new);
		registerScreen(event, Content.filingCabinetMenu.get(), FilingCabinetScreen::new);
		registerScreen(event, Content.exporterMenu.get(), ExporterScreen::new);
		registerScreen(event, Content.extractorMenu.get(), ExtractorScreen::new);
		registerScreen(event, Content.ejectorMenu.get(), EjectorScreen::new);
		registerScreen(event, Content.disposalMenu.get(), DisposalScreen::new);
	}

	private static <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void registerScreen(RegisterEvent event, MenuType<M> type,
			MenuScreens.ScreenConstructor<M, U> factory) {
		// The menu types are registered before the client registries
		event.register(ClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(type), () -> factory);
	}

	private static void registerOverlays(AddGuiOverlayLayersEvent event) {
		event.getLayeredDraw().add(CONFIGURATOR_OVERLAY_ID, ForgeModClient::renderConfiguratorOverlay);
	}

	public static void renderConfiguratorOverlay(GuiGraphicsExtractor gr, DeltaTracker p_348559_) {
		ClientUtil.drawConfiguratorOverlay(gr);
	}

	public static void getTooltip(ItemTooltipEvent evt) {
		ClientUtil.collectExtraTooltips(evt.getItemStack(), evt.getToolTip());
	}

	private static void initKeybinds(RegisterKeyMappingsEvent evt) {
		StorageModClient.openTerm = new KeyMapping("key.simple_storage_remastered.open_terminal", KeyConflictContext.IN_GAME, InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_B), KeyMapping.Category.GAMEPLAY, 0);
		evt.register(StorageModClient.openTerm);
		// Unbound by default, like on Fabric
		StorageModClient.toggleRestock = new KeyMapping("key.simple_storage_remastered.toggle_restock", KeyConflictContext.IN_GAME, InputConstants.UNKNOWN, KeyMapping.Category.GAMEPLAY, 0);
		evt.register(StorageModClient.toggleRestock);
		StorageModClient.highlightNetwork = new KeyMapping("key.simple_storage_remastered.highlight_network", KeyConflictContext.IN_GAME, InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_H), KeyMapping.Category.GAMEPLAY, 0);
		evt.register(StorageModClient.highlightNetwork);
	}

	/** Tint layers a mimicked block can have: Forge takes one tint source per layer. */
	private static final int TINT_LAYERS = 4;

	private static void registerColors(RegisterColorHandlersEvent.Block event) {
		List<BlockTintSource> layers = IntStream.range(0, TINT_LAYERS).mapToObj(ForgeModClient::paintedTint).toList();
		event.register(layers, Content.paintedTrim.get(), Content.invCableFramed.get(), Content.invProxy.get(), Content.invCableConnectorFramed.get());
	}

	/** Tint layer {@code layer} of the block this one is painted with, white (-1) without one. */
	private static BlockTintSource paintedTint(int layer) {
		return new BlockTintSource() {
			@Override
			public int color(BlockState state) {
				return -1;
			}

			@Override
			public int colorInWorld(BlockState state, BlockAndTintGetter world, BlockPos pos) {
				try {
					BlockState mimicBlock = ((PaintedBlockEntity)world.getBlockEntity(pos)).getPaintedBlockState();
					BlockTintSource source = Minecraft.getInstance().getBlockColors().getTintSource(mimicBlock, layer);
					return source == null ? -1 : source.colorInWorld(mimicBlock, world, pos);
				} catch (Exception e) {
					StorageMod.LOGGER.debug("Failed to get painted block color", e);
					return -1;
				}
			}

			// a grass block tints its faces but not its particles
			@Override
			public int colorAsTerrainParticle(BlockState state, BlockAndTintGetter world, BlockPos pos) {
				if(world.getBlockEntity(pos) instanceof PaintedBlockEntity painted) {
					BlockState mimicBlock = painted.getPaintedBlockState();
					BlockTintSource source = mimicBlock == null ? null : Minecraft.getInstance().getBlockColors().getTintSource(mimicBlock, layer);
					if(source != null)return source.colorAsTerrainParticle(mimicBlock, world, pos);
				}
				return -1;
			}
		};
	}

	private static void bakeModels(ModelEvent.ModifyBakingResult event) {
		bindPaintedModel(event, Content.paintedTrim);
		bindPaintedModel(event, Content.invCableFramed);
		bindPaintedModel(event, Content.invProxy);
		bindPaintedModel(event, Content.invCableConnectorFramed);
	}

	private static void bindPaintedModel(ModelEvent.ModifyBakingResult event, GameObject<? extends Block> block) {
		block.get().getStateDefinition().getPossibleStates().forEach(st -> {
			BlockStateModel m = event.getResults().blockStateModels().get(st);
			if (m != null && !(m instanceof BakedPaintedModel))
				event.getResults().blockStateModels().put(st, new BakedPaintedModel(block.get(), m));
		});
	}

	/** The outlines, submitted with the level (mixin/LevelRendererMixin). */
	public static void submitOutlines(SubmitNodeCollector collector) {
		PoseStack ps = new PoseStack();
		ClientUtil.drawTerminalOutline(ps, collector);
		ClientUtil.drawConfiguratorOutline(ps, collector);
		ItemLocatorClient.render(ps, collector);
	}

	/** The first pack search runs before Forge has loaded the client config, so the file is read then. */
	private static boolean darkMode() {
		if (ForgeConfig.clientSpec.isLoaded()) return Config.darkMode();
		Path file = FMLPaths.CONFIGDIR.get().resolve(StorageMod.modid + "-client.toml");
		if (!Files.exists(file)) return false;
		try (Reader in = Files.newBufferedReader(file)) {
			return Boolean.TRUE.equals(new TomlParser().parse(in).get("darkMode"));
		} catch (IOException | ParsingException e) {
			return false;
		}
	}

	private static void addPacks(AddPackFindersEvent e) {
		if (e.getPackType() == PackType.CLIENT_RESOURCES) {
			e.addRepositorySource(DarkMode.source(new PathPackResources.PathResourcesSupplier(
					ModList.getModFileById(StorageMod.modid).getFile().findResource(DarkMode.PACK_PATH)), ForgeModClient::darkMode));
		}
	}

	public static void clientTick(TickEvent.ClientTickEvent.Post evt) {
		DarkMode.tick(Minecraft.getInstance());
		if (Minecraft.getInstance().player == null)
			return;

		if(StorageModClient.openTerm.consumeClick()) {
			NetworkHandler.openTerminal();
		}
		if(StorageModClient.toggleRestock.consumeClick()) {
			NetworkHandler.toggleRestock();
		}
		if(StorageModClient.highlightNetwork.consumeClick()) {
			ItemLocatorClient.requestNetwork(Minecraft.getInstance());
		}
	}

	public static void onLogIn(ClientPlayerNetworkEvent.LoggingIn evt) {
		clearWorldState();
	}

	public static void onLogOut(ClientPlayerNetworkEvent.LoggingOut evt) {
		clearWorldState();
	}

	/** Nothing of the world just left may stay on the client. */
	private static void clearWorldState() {
		ItemLocatorClient.clear();
		FrameLabelsClient.clear();
	}

	/**
	 * Builder's Reach: fires right before vanilla looks for the picked item in the inventory. Survival
	 * pick-block that will find nothing there asks the server to pull the block from storage. Vanilla
	 * still runs afterwards (and does nothing, as it finds no slot).
	 */
	public static void onPickBlock(InputEvent.InteractionKeyMappingTriggered.PickBlock evt) {
		Minecraft mc = Minecraft.getInstance();
		Player player = mc.player;
		if (player == null || mc.level == null)return;
		if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK)return;
		if (player.getAbilities().instabuild || player.isSpectator())return;
		if (!Config.get().buildersReachEnabled)return;
		BlockState state = mc.level.getBlockState(hit.getBlockPos());
		if (state.isAir())return;
		ItemStack stack = state.getCloneItemStack(mc.level, hit.getBlockPos(), false);
		if (stack.isEmpty())return;
		if (player.getInventory().findSlotMatchingItem(stack) != -1)return;
		boolean hasTerminal = PlayerInvUtil.findItem(player, s -> s.getItem() instanceof WirelessTerminal && s.has(Content.boundPosComponent.get()), false, s -> true);
		if (!hasTerminal)return;
		NetworkHandler.pickFromStorage(hit);
	}
}
