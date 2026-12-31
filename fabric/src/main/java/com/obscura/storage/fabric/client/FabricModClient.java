package com.obscura.storage.fabric.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import java.io.InputStreamReader;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.networking.v1.ClientLoginNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;

import com.obscura.storage.StorageMod;
import com.obscura.storage.StorageModClient;
import com.obscura.storage.Content;
import com.obscura.storage.Config;
import com.obscura.storage.fabric.FabricConfig;
import com.obscura.storage.fabric.FabricMod;
import com.obscura.storage.block.entity.PaintedBlockEntity;
import com.obscura.storage.client.ClientUtil;
import com.obscura.storage.client.DarkMode;
import com.obscura.storage.client.FrameLabelsClient;
import com.obscura.storage.client.ItemLocatorClient;
import com.obscura.storage.migration.LegacyFiles;
import com.obscura.storage.network.NetworkHandler;
import com.obscura.storage.platform.services.IRecipeChoiceIntegration;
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

import io.netty.buffer.ByteBufInputStream;
import io.netty.buffer.Unpooled;

public class FabricModClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// Key bindings saved under the old names (before v5.0.0). Client entrypoints run before the game
		// creates its Options, so the copied lines are read this very start.
		LegacyFiles.migrateKeyBindings(FabricLoader.getInstance().getGameDir().resolve("options.txt"));
		MenuScreens.register(Content.storageTerminalMenu.get(), StorageTerminalScreen::new);
		MenuScreens.register(Content.craftingTerminalMenu.get(), CraftingTerminalScreen::new);
		MenuScreens.register(WorkshopTerminalScreen.menuType(), WorkshopTerminalScreen::create);
		MenuScreens.register(Content.invConfigMenu.get(), InventoryConfiguratorScreen::new);
		MenuScreens.register(Content.levelEmitterMenu.get(), LevelEmitterScreen::new);
		MenuScreens.register(Content.inventoryLink.get(), InventoryLinkScreen::new);
		MenuScreens.register(Content.itemFilterMenu.get(), ItemFilterScreen::new);
		MenuScreens.register(Content.tagItemFilterMenu.get(), TagItemFilterScreen::new);
		MenuScreens.register(Content.conditionFilterMenu.get(), ConditionFilterScreen::new);
		MenuScreens.register(Content.filingCabinetMenu.get(), FilingCabinetScreen::new);
		MenuScreens.register(Content.exporterMenu.get(), ExporterScreen::new);
		MenuScreens.register(Content.extractorMenu.get(), ExtractorScreen::new);
		MenuScreens.register(Content.ejectorMenu.get(), EjectorScreen::new);
		MenuScreens.register(Content.disposalMenu.get(), DisposalScreen::new);

		BlockRenderLayerMap.putBlock(Content.paintedTrim.get(), ChunkSectionLayer.TRANSLUCENT);
		BlockRenderLayerMap.putBlock(Content.invCableFramed.get(), ChunkSectionLayer.TRANSLUCENT);
		BlockRenderLayerMap.putBlock(Content.levelEmitter.get(), ChunkSectionLayer.CUTOUT);
		BlockRenderLayerMap.putBlock(Content.invCableConnectorFramed.get(), ChunkSectionLayer.TRANSLUCENT);
		BlockRenderLayerMap.putBlock(Content.invProxy.get(), ChunkSectionLayer.TRANSLUCENT);

		FabricClientNetwork.registerClient();

		ModelLoadingPlugin.register(ctx -> {
			Set<Block> painted = Set.of(Content.paintedTrim.get(), Content.invCableFramed.get(), Content.invProxy.get(),
					Content.invCableConnectorFramed.get());
			BakedPaintedModel.clearCache();
			ctx.modifyBlockModelAfterBake().register((p, c) -> {
				if (painted.contains(c.state().getBlock()) && !(p instanceof BakedPaintedModel)) {
					return new BakedPaintedModel(p);
				}
				return p;
			});
		});

		ColorProviderRegistry.BLOCK.register((state, world, pos, tintIndex) -> {
			if (world != null) {
				try {
					BlockState mimicBlock = ((PaintedBlockEntity)world.getBlockEntity(pos)).getPaintedBlockState();
					return Minecraft.getInstance().getBlockColors().getColor(mimicBlock, world, pos, tintIndex);
				} catch (Exception var8) {
					StorageMod.LOGGER.debug("Failed to get painted block color", var8);
					return -1;
				}
			}
			return -1;
		}, Content.paintedTrim.get(), Content.invCableFramed.get(), Content.invCableConnectorFramed.get(), Content.invProxy.get());

		WorldRenderEvents.END_MAIN.register(ctx -> {
			PoseStack ps = new PoseStack();
			ps.pushPose();
			ClientUtil.drawTerminalOutline(ps);
			ClientUtil.drawConfiguratorOutline(ps);
			ps.popPose();
			ItemLocatorClient.render();
		});

		ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> clearWorldState());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> clearWorldState());

		ClientLoginNetworking.registerGlobalReceiver(StorageMod.id("config"), (mc, handler, buf, fc) -> {
			FabricConfig read;
			try (InputStreamReader reader = new InputStreamReader(new ByteBufInputStream(buf))){
				read = FabricMod.gson.fromJson(reader, FabricConfig.class);
			} catch (Exception e) {
				StorageMod.LOGGER.warn("Error loading server config", e);
				return CompletableFuture.completedFuture(null);
			}
			Config received = new Config();
			read.fill(received);
			Config.use(received);
			StorageMod.LOGGER.info("Received server config");
			return CompletableFuture.completedFuture(new FriendlyByteBuf(Unpooled.EMPTY_BUFFER));
		});

		StorageModClient.openTerm = new KeyMapping("key.simple_storage_remastered.open_terminal", InputConstants.KEY_B, KeyMapping.Category.GAMEPLAY);
		KeyBindingHelper.registerKeyBinding(StorageModClient.openTerm);
		StorageModClient.toggleRestock = new KeyMapping("key.simple_storage_remastered.toggle_restock", InputConstants.UNKNOWN.getValue(), KeyMapping.Category.GAMEPLAY);
		KeyBindingHelper.registerKeyBinding(StorageModClient.toggleRestock);
		StorageModClient.highlightNetwork = new KeyMapping("key.simple_storage_remastered.highlight_network", InputConstants.KEY_H, KeyMapping.Category.GAMEPLAY);
		KeyBindingHelper.registerKeyBinding(StorageModClient.highlightNetwork);

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			DarkMode.tick(client);
			if (client.player == null)
				return;

			if(StorageModClient.openTerm.consumeClick()) {
				NetworkHandler.openTerminal();
			}
			if(StorageModClient.toggleRestock.consumeClick()) {
				NetworkHandler.toggleRestock();
			}
			if(StorageModClient.highlightNetwork.consumeClick()) {
				ItemLocatorClient.requestNetwork(client);
			}
		});

		ItemTooltipCallback.EVENT.register((s, t, c, l) -> {
			ClientUtil.collectExtraTooltips(s, l);
		});

		ClientLifecycleEvents.CLIENT_STARTED.register(mc -> {
			HudElementRegistry.addLast(StorageMod.id("configurator_overlay"), (gr, tr) -> ClientUtil.drawConfiguratorOverlay(gr));
		});

		if (StorageMod.polymorph)IRecipeChoiceIntegration.INSTANCE.registerClient();
	}

	/** Nothing of the world just left may stay on the client. */
	private static void clearWorldState() {
		ItemLocatorClient.clear();
		FrameLabelsClient.clear();
	}
}
