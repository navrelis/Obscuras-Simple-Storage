package com.obscura.storage.fabric.client;

import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Registry;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.color.block.BlockTintSource;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import java.io.InputStreamReader;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.networking.v1.ClientLoginNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;

import com.obscura.storage.menu.WorkshopTerminalMenu;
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
		registerScreen(Content.storageTerminalMenu.get(), StorageTerminalScreen::new);
		registerScreen(Content.craftingTerminalMenu.get(), CraftingTerminalScreen::new);
		registerScreen(WorkshopTerminalMenu.screenType(), WorkshopTerminalScreen::create);
		registerScreen(Content.invConfigMenu.get(), InventoryConfiguratorScreen::new);
		registerScreen(Content.levelEmitterMenu.get(), LevelEmitterScreen::new);
		registerScreen(Content.inventoryLink.get(), InventoryLinkScreen::new);
		registerScreen(Content.itemFilterMenu.get(), ItemFilterScreen::new);
		registerScreen(Content.tagItemFilterMenu.get(), TagItemFilterScreen::new);
		registerScreen(Content.conditionFilterMenu.get(), ConditionFilterScreen::new);
		registerScreen(Content.filingCabinetMenu.get(), FilingCabinetScreen::new);
		registerScreen(Content.exporterMenu.get(), ExporterScreen::new);
		registerScreen(Content.extractorMenu.get(), ExtractorScreen::new);
		registerScreen(Content.ejectorMenu.get(), EjectorScreen::new);
		registerScreen(Content.disposalMenu.get(), DisposalScreen::new);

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

		BlockColorRegistry.register((state, world, pos, tints) -> {
			try {
				BlockState mimicBlock = ((PaintedBlockEntity)world.getBlockEntity(pos)).getPaintedBlockState();
				for (BlockTintSource source : Minecraft.getInstance().getBlockColors().getTintSources(mimicBlock))
					tints.add(source.colorInWorld(mimicBlock, world, pos));
			} catch (Exception e) {
				StorageMod.LOGGER.debug("Failed to get painted block color", e);
			}
		}, Content.paintedTrim.get(), Content.invCableFramed.get(), Content.invCableConnectorFramed.get(), Content.invProxy.get());

		LevelRenderEvents.COLLECT_SUBMITS.register(ctx -> {
			PoseStack ps = new PoseStack();
			ClientUtil.drawTerminalOutline(ps, ctx.submitNodeCollector());
			ClientUtil.drawConfiguratorOutline(ps, ctx.submitNodeCollector());
			ItemLocatorClient.render(ps, ctx.submitNodeCollector());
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
		KeyMappingHelper.registerKeyMapping(StorageModClient.openTerm);
		StorageModClient.toggleRestock = new KeyMapping("key.simple_storage_remastered.toggle_restock", InputConstants.UNKNOWN.getValue(), KeyMapping.Category.GAMEPLAY);
		KeyMappingHelper.registerKeyMapping(StorageModClient.toggleRestock);
		StorageModClient.highlightNetwork = new KeyMapping("key.simple_storage_remastered.highlight_network", InputConstants.KEY_H, KeyMapping.Category.GAMEPLAY);
		KeyMappingHelper.registerKeyMapping(StorageModClient.highlightNetwork);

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
			HudElementRegistry.addLast(StorageMod.id("configurator_overlay"), gr -> ClientUtil.drawConfiguratorOverlay(gr));
		});

		if (StorageMod.polymorph)IRecipeChoiceIntegration.INSTANCE.registerClient();
	}

	/** MenuScreens.register is private since 26.4; screens are entries of a client registry. */
	private static <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void registerScreen(MenuType<M> type, MenuScreens.ScreenConstructor<M, U> factory) {
		Registry.register(BuiltInClientRegistries.MENU_SCREEN, ResourceKey.create(ClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(type)), factory);
	}

	/** Nothing of the world just left may stay on the client. */
	private static void clearWorldState() {
		ItemLocatorClient.clear();
		FrameLabelsClient.clear();
	}
}
