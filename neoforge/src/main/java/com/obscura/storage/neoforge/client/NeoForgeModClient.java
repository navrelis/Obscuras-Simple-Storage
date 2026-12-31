package com.obscura.storage.neoforge.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.resource.JarContentsPackResources;
import net.minecraft.server.packs.PackType;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;

import com.obscura.storage.menu.WorkshopTerminalMenu;
import com.obscura.storage.StorageMod;
import com.obscura.storage.StorageModClient;
import com.obscura.storage.Content;
import com.obscura.storage.Config;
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

public class NeoForgeModClient {
	public static final Identifier CONFIGURATOR_OVERLAY_ID = Identifier.tryBuild(StorageMod.modid, "configurator_info");

	public static void preInit(ModContainer mc, IEventBus bus) {
		// Key bindings saved under the old names (before v5.0.0). NeoForge reads the key bindings from
		// options.txt again after mod loading, so the copied lines are picked up this start.
		LegacyFiles.migrateKeyBindings(FMLPaths.GAMEDIR.get().resolve("options.txt"));
		bus.addListener(NeoForgeModClient::registerColors);
		bus.addListener(NeoForgeModClient::initKeybinds);
		bus.addListener(NeoForgeModClient::bakeModels);
		bus.addListener(NeoForgeModClient::registerScreens);
		bus.addListener(NeoForgeModClient::registerOverlays);
		bus.addListener(NeoForgeModClient::addPacks);
		mc.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
	}

	private static void addPacks(AddPackFindersEvent e) {
		if (e.getPackType() == PackType.CLIENT_RESOURCES) {
			var contents = ModList.get().getModFileById(StorageMod.modid).getFile().getContents();
			e.addRepositorySource(DarkMode.source(new JarContentsPackResources.JarContentsResourcesSupplier(contents, DarkMode.PACK_PATH)));
		}
	}

	// Menu screens are entries of a client registry since 26.4.
	private static void registerScreens(RegisterEvent e) {
		if (!ClientRegistries.MENU_SCREEN.equals(e.getRegistryKey()))return;
		registerScreen(e, Content.storageTerminalMenu.get(), StorageTerminalScreen::new);
		registerScreen(e, Content.craftingTerminalMenu.get(), CraftingTerminalScreen::new);
		registerScreen(e, WorkshopTerminalMenu.screenType(), WorkshopTerminalScreen::create);
		registerScreen(e, Content.levelEmitterMenu.get(), LevelEmitterScreen::new);
		registerScreen(e, Content.inventoryLink.get(), InventoryLinkScreen::new);
		registerScreen(e, Content.itemFilterMenu.get(), ItemFilterScreen::new);
		registerScreen(e, Content.tagItemFilterMenu.get(), TagItemFilterScreen::new);
		registerScreen(e, Content.conditionFilterMenu.get(), ConditionFilterScreen::new);
		registerScreen(e, Content.invConfigMenu.get(), InventoryConfiguratorScreen::new);
		registerScreen(e, Content.filingCabinetMenu.get(), FilingCabinetScreen::new);
		registerScreen(e, Content.exporterMenu.get(), ExporterScreen::new);
		registerScreen(e, Content.extractorMenu.get(), ExtractorScreen::new);
		registerScreen(e, Content.ejectorMenu.get(), EjectorScreen::new);
		registerScreen(e, Content.disposalMenu.get(), DisposalScreen::new);
	}

	private static <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void registerScreen(RegisterEvent e, MenuType<M> type, MenuScreens.ScreenConstructor<M, U> factory) {
		e.register(ClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(type), () -> factory);
	}

	/** Main thread (enqueued from FMLClientSetupEvent). The render layers come from the textures. */
	public static void clientSetup() {
		NeoForge.EVENT_BUS.register(NeoForgeModClient.class);
	}

	public static void registerOverlays(RegisterHudLayersEvent event) {
		event.registerAboveAll(CONFIGURATOR_OVERLAY_ID, NeoForgeModClient::renderConfiguratorOverlay);
	}

	public static void renderConfiguratorOverlay(GuiGraphicsExtractor gr) {
		ClientUtil.drawConfiguratorOverlay(gr);
	}

	@SubscribeEvent
	public static void getTooltip(ItemTooltipEvent evt) {
		ClientUtil.collectExtraTooltips(evt.getItemStack(), evt.getToolTip());
	}

	private static void initKeybinds(RegisterKeyMappingsEvent evt) {
		StorageModClient.openTerm = new KeyMapping("key.simple_storage_remastered.open_terminal", KeyConflictContext.IN_GAME, InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_B), KeyMapping.Category.GAMEPLAY);
		evt.register(StorageModClient.openTerm);
		// Unbound by default, like on Fabric
		StorageModClient.toggleRestock = new KeyMapping("key.simple_storage_remastered.toggle_restock", KeyConflictContext.IN_GAME, InputConstants.UNKNOWN, KeyMapping.Category.GAMEPLAY);
		evt.register(StorageModClient.toggleRestock);
		StorageModClient.highlightNetwork = new KeyMapping("key.simple_storage_remastered.highlight_network", KeyConflictContext.IN_GAME, InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_H), KeyMapping.Category.GAMEPLAY);
		evt.register(StorageModClient.highlightNetwork);
	}

	/** Tint layers a painted block passes through to the block it is painted with. */
	private static final int TINT_LAYERS = 4;

	private static void registerColors(RegisterColorHandlersEvent.BlockTintSources event) {
		List<BlockTintSource> layers = new ArrayList<>(TINT_LAYERS);
		for (int i = 0; i < TINT_LAYERS; i++)layers.add(paintedTint(i));
		event.register(layers, Content.paintedTrim.get(), Content.invCableFramed.get(), Content.invProxy.get(), Content.invCableConnectorFramed.get());
	}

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
				} catch (Exception var8) {
					StorageMod.LOGGER.debug("Failed to get painted block color", var8);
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
			BlockStateModel m = event.getBakingResult().blockStateModels().get(st);
			if (m != null && !(m instanceof BakedPaintedModel))
				event.getBakingResult().blockStateModels().put(st, new BakedPaintedModel(block.get(), m));
		});
	}

	@SubscribeEvent
	public static void renderWorldOutline(SubmitCustomGeometryEvent evt) {
		PoseStack ps = evt.getPoseStack();
		ps.pushPose();
		ClientUtil.drawTerminalOutline(ps, evt.getSubmitNodeCollector());
		ClientUtil.drawConfiguratorOutline(ps, evt.getSubmitNodeCollector());
		ItemLocatorClient.render(ps, evt.getSubmitNodeCollector());
		ps.popPose();
	}

	@SubscribeEvent
	public static void clientTick(ClientTickEvent.Post evt) {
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

	@SubscribeEvent
	public static void onLogIn(ClientPlayerNetworkEvent.LoggingIn evt) {
		clearWorldState();
	}

	@SubscribeEvent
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
	@SubscribeEvent
	public static void onPickBlock(InputEvent.InteractionKeyMappingTriggered evt) {
		if (!evt.isPickBlock())return;
		Minecraft mc = Minecraft.getInstance();
		Player player = mc.player;
		if (player == null || mc.level == null)return;
		if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK)return;
		if (player.getAbilities().instabuild || player.isSpectator())return;
		if (!Config.get().buildersReachEnabled)return;
		BlockState state = mc.level.getBlockState(hit.getBlockPos());
		if (state.isAir())return;
		ItemStack stack = state.getCloneItemStack(hit.getBlockPos(), mc.level, false, player);
		if (stack.isEmpty())return;
		if (player.getInventory().findSlotMatchingItem(stack) != -1)return;
		boolean hasTerminal = PlayerInvUtil.findItem(player, s -> s.getItem() instanceof WirelessTerminal && s.has(Content.boundPosComponent.get()), false, s -> true);
		if (!hasTerminal)return;
		NetworkHandler.pickFromStorage(hit);
	}
}
