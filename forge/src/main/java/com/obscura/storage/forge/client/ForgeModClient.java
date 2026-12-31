package com.obscura.storage.forge.client;

import javax.annotation.Nullable;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.LevelTargetBundle;
import com.mojang.blaze3d.framegraph.FramePass;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.AddFramePassEvent;
import net.minecraftforge.client.FramePassManager;
import net.minecraft.client.renderer.state.LevelRenderState;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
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
		FMLClientSetupEvent.getBus(bus).addListener(ForgeModClient::clientSetup);
		AddGuiOverlayLayersEvent.BUS.addListener(ForgeModClient::registerOverlays);
		AddPackFindersEvent.BUS.addListener(ForgeModClient::addPacks);

		ItemTooltipEvent.BUS.addListener(ForgeModClient::getTooltip);
		TickEvent.ClientTickEvent.Post.BUS.addListener(ForgeModClient::clientTick);
		ClientPlayerNetworkEvent.LoggingIn.BUS.addListener(ForgeModClient::onLogIn);
		ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(ForgeModClient::onLogOut);
		InputEvent.InteractionKeyMappingTriggered.BUS.addListener(ForgeModClient::onPickBlock);
		AddFramePassEvent.BUS.addListener(ForgeModClient::addOutlinePass);
	}

	@SuppressWarnings("deprecation")
	private static void clientSetup(FMLClientSetupEvent event) {
		event.enqueueWork(() -> {
			MenuScreens.register(Content.storageTerminalMenu.get(), StorageTerminalScreen::new);
			MenuScreens.register(Content.craftingTerminalMenu.get(), CraftingTerminalScreen::new);
			MenuScreens.register(WorkshopTerminalScreen.menuType(), WorkshopTerminalScreen::create);
			MenuScreens.register(Content.levelEmitterMenu.get(), LevelEmitterScreen::new);
			MenuScreens.register(Content.inventoryLink.get(), InventoryLinkScreen::new);
			MenuScreens.register(Content.itemFilterMenu.get(), ItemFilterScreen::new);
			MenuScreens.register(Content.tagItemFilterMenu.get(), TagItemFilterScreen::new);
			MenuScreens.register(Content.conditionFilterMenu.get(), ConditionFilterScreen::new);
			MenuScreens.register(Content.invConfigMenu.get(), InventoryConfiguratorScreen::new);
			MenuScreens.register(Content.filingCabinetMenu.get(), FilingCabinetScreen::new);
			MenuScreens.register(Content.exporterMenu.get(), ExporterScreen::new);
			MenuScreens.register(Content.extractorMenu.get(), ExtractorScreen::new);
			MenuScreens.register(Content.ejectorMenu.get(), EjectorScreen::new);
			MenuScreens.register(Content.disposalMenu.get(), DisposalScreen::new);

			// Same layers as the Fabric build (BlockRenderLayerMap). The painted model asks for the
			// layers of the model it actually draws, and these for the unpainted look.
			ItemBlockRenderTypes.setRenderLayer(Content.paintedTrim.get(), ChunkSectionLayer.TRANSLUCENT);
			ItemBlockRenderTypes.setRenderLayer(Content.invCableFramed.get(), ChunkSectionLayer.TRANSLUCENT);
			ItemBlockRenderTypes.setRenderLayer(Content.levelEmitter.get(), ChunkSectionLayer.CUTOUT);
			ItemBlockRenderTypes.setRenderLayer(Content.invCableConnectorFramed.get(), ChunkSectionLayer.TRANSLUCENT);
			ItemBlockRenderTypes.setRenderLayer(Content.invProxy.get(), ChunkSectionLayer.TRANSLUCENT);
		});
	}

	private static void registerOverlays(AddGuiOverlayLayersEvent event) {
		event.getLayeredDraw().add(CONFIGURATOR_OVERLAY_ID, ForgeModClient::renderConfiguratorOverlay);
	}

	public static void renderConfiguratorOverlay(GuiGraphics gr, DeltaTracker p_348559_) {
		ClientUtil.drawConfiguratorOverlay(gr);
	}

	public static void getTooltip(ItemTooltipEvent evt) {
		ClientUtil.collectExtraTooltips(evt.getItemStack(), evt.getToolTip());
	}

	private static void initKeybinds(RegisterKeyMappingsEvent evt) {
		StorageModClient.openTerm = new KeyMapping("key.simple_storage_remastered.open_terminal", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM.getOrCreate(InputConstants.KEY_B), KeyMapping.Category.GAMEPLAY, 0);
		evt.register(StorageModClient.openTerm);
		// Unbound by default, like on Fabric
		StorageModClient.toggleRestock = new KeyMapping("key.simple_storage_remastered.toggle_restock", KeyConflictContext.IN_GAME, InputConstants.UNKNOWN, KeyMapping.Category.GAMEPLAY, 0);
		evt.register(StorageModClient.toggleRestock);
		StorageModClient.highlightNetwork = new KeyMapping("key.simple_storage_remastered.highlight_network", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM.getOrCreate(InputConstants.KEY_H), KeyMapping.Category.GAMEPLAY, 0);
		evt.register(StorageModClient.highlightNetwork);
	}

	private static void registerColors(RegisterColorHandlersEvent.Block event) {
		event.register(ForgeModClient::getColor, Content.paintedTrim.get(), Content.invCableFramed.get(), Content.invProxy.get(), Content.invCableConnectorFramed.get());
	}

	private static int getColor(BlockState state, @Nullable BlockAndTintGetter world, @Nullable BlockPos pos, int tintIndex) {
		if (world != null && pos != null) {
			try {
				BlockState mimicBlock = ((PaintedBlockEntity)world.getBlockEntity(pos)).getPaintedBlockState();
				return Minecraft.getInstance().getBlockColors().getColor(mimicBlock, world, pos, tintIndex);
			} catch (Exception var8) {
				StorageMod.LOGGER.debug("Failed to get painted block color", var8);
				return -1;
			}
		}
		return -1;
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

	/** The outlines, drawn into the main target. The camera rotation is already on the model view stack. */
	private static void addOutlinePass(AddFramePassEvent event) {
		event.addPass(StorageMod.id("outlines"), new FramePassManager.PassDefinition() {
			@Override
			public void extracts(LevelTargetBundle targets, FramePass pass, DeltaTracker deltaTracker) {
				targets.main = pass.readsAndWrites(targets.main);
			}

			@Override
			public void executes(LevelRenderState state) {
				PoseStack ps = new PoseStack();
				ClientUtil.drawTerminalOutline(ps);
				ClientUtil.drawConfiguratorOutline(ps);
				ItemLocatorClient.render();
				Minecraft.getInstance().renderBuffers().bufferSource().endBatch();
			}
		});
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
					ModList.get().getModFileById(StorageMod.modid).getFile().findResource(DarkMode.PACK_PATH)), ForgeModClient::darkMode));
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
		ItemStack stack = state.getCloneItemStack(mc.level, hit.getBlockPos(), false);
		if (stack.isEmpty())return;
		if (player.getInventory().findSlotMatchingItem(stack) != -1)return;
		boolean hasTerminal = PlayerInvUtil.findItem(player, s -> s.getItem() instanceof WirelessTerminal && s.has(Content.boundPosComponent.get()), false, s -> true);
		if (!hasTerminal)return;
		NetworkHandler.pickFromStorage(hit);
	}
}
