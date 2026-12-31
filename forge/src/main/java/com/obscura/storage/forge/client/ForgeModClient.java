package com.obscura.storage.forge.client;

import com.obscura.storage.forge.ForgeConfig;
import com.electronwill.nightconfig.toml.TomlParser;
import com.electronwill.nightconfig.core.io.ParsingException;
import java.nio.file.Path;
import java.nio.file.Files;
import java.io.Reader;
import java.io.IOException;
import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.StorageTags;
import com.obscura.storage.Config;
import com.obscura.storage.StorageModClient;
import com.obscura.storage.forge.ForgeMod;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.minecraft.server.packs.PackType;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLPaths;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import com.obscura.storage.block.IConfiguratorHighlight;
import com.obscura.storage.client.CustomRenderTypes;
import com.obscura.storage.client.DarkMode;
import com.obscura.storage.client.FrameLabelsClient;
import com.obscura.storage.client.ItemLocatorClient;
import com.obscura.storage.screen.ConditionFilterScreen;
import com.obscura.storage.migration.LegacyFiles;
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
import com.obscura.storage.item.BoundTerminal;
import com.obscura.storage.item.WirelessTerminal;
import com.obscura.storage.item.WirelessTerminalItem;
import com.obscura.storage.network.NetworkHandler;
import com.obscura.storage.block.entity.PaintedBlockEntity;
import com.obscura.storage.components.ConfiguratorComponent;
import com.obscura.storage.platform.GameObject;
import com.obscura.storage.util.PlayerInvUtil;

public class ForgeModClient {

	/** Called from the mod constructor on the client. */
	public static void preInit() {
		// Key bindings saved under the old names (before v5.0.0). Mods are constructed after the game read
		// options.txt, and Forge reads it again once mod loading is done, so the copied lines are used.
		LegacyFiles.migrateKeyBindings(FMLPaths.GAMEDIR.get().resolve("options.txt"));
		IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
		bus.addListener(ForgeModClient::clientSetup);
		bus.addListener(ForgeModClient::registerColors);
		bus.addListener(ForgeModClient::initKeybinds);
		bus.addListener(ForgeModClient::bakeModels);
		bus.addListener(ForgeModClient::registerOverlays);
		bus.addListener(ForgeModClient::addPacks);

		IEventBus forge = MinecraftForge.EVENT_BUS;
		forge.addListener(ForgeModClient::renderLevel);
		forge.addListener(ForgeModClient::renderHighlight);
		forge.addListener(ForgeModClient::clientTick);
		forge.addListener(ForgeModClient::getTooltip);
		forge.addListener(ForgeModClient::onPickBlockKey);
		forge.addListener(ForgeModClient::onLogIn);
		forge.addListener(ForgeModClient::onLogOut);
	}

	@SuppressWarnings("removal")
	private static void clientSetup(FMLClientSetupEvent event) {
		event.enqueueWork(() -> {
			MenuScreens.register(Content.storageTerminal.get(), StorageTerminalScreen::new);
			MenuScreens.register(Content.craftingTerminalCont.get(), CraftingTerminalScreen::new);
		if (StorageMod.polymorph)com.obscura.storage.platform.services.IRecipeChoiceIntegration.INSTANCE.registerClient();
			MenuScreens.register(WorkshopTerminalScreen.menuType(), WorkshopTerminalScreen::create);
			MenuScreens.register(Content.levelEmitterConatiner.get(), LevelEmitterScreen::new);
			MenuScreens.register(Content.inventoryLink.get(), InventoryLinkScreen::new);
			MenuScreens.register(Content.itemFilterConatiner.get(), ItemFilterScreen::new);
			MenuScreens.register(Content.tagItemFilterConatiner.get(), TagItemFilterScreen::new);
			MenuScreens.register(Content.conditionFilterConatiner.get(), ConditionFilterScreen::new);
			MenuScreens.register(Content.invConfigConatiner.get(), InventoryConfiguratorScreen::new);
			MenuScreens.register(Content.filingCabinetContainer.get(), FilingCabinetScreen::new);
			MenuScreens.register(Content.exporterMenu.get(), ExporterScreen::new);
			MenuScreens.register(Content.extractorMenu.get(), ExtractorScreen::new);
			MenuScreens.register(Content.ejectorMenu.get(), EjectorScreen::new);
			MenuScreens.register(Content.disposalMenu.get(), DisposalScreen::new);
		});
		// The painted blocks choose their layers in their model (the painted block's layers)
		ItemBlockRenderTypes.setRenderLayer(Content.levelEmitter.get(), RenderType.cutout());
	}

	private static void initKeybinds(RegisterKeyMappingsEvent evt) {
		StorageModClient.openTerm = new KeyMapping("key.simple_storage_remastered.open_terminal", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM.getOrCreate(InputConstants.KEY_B), KeyMapping.CATEGORY_GAMEPLAY);
		evt.register(StorageModClient.openTerm);
		StorageModClient.toggleRestock = new KeyMapping("key.simple_storage_remastered.toggle_restock", KeyConflictContext.IN_GAME, InputConstants.UNKNOWN, KeyMapping.CATEGORY_GAMEPLAY);
		evt.register(StorageModClient.toggleRestock);
		StorageModClient.highlightNetwork = new KeyMapping("key.simple_storage_remastered.highlight_network", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM.getOrCreate(InputConstants.KEY_H), KeyMapping.CATEGORY_GAMEPLAY);
		evt.register(StorageModClient.highlightNetwork);
	}

	private static void registerColors(RegisterColorHandlersEvent.Block event) {
		event.register(ForgeModClient::getColor, Content.paintedTrim.get(), Content.invCablePainted.get(), Content.invCableConnectorPainted.get(), Content.invProxyPainted.get());
	}

	private static int getColor(BlockState state, @Nullable BlockAndTintGetter world, @Nullable BlockPos pos, int tintIndex) {
		if (world != null && pos != null) {
			try {
				BlockState mimicBlock = ((PaintedBlockEntity)world.getBlockEntity(pos)).getPaintedBlockState();
				return Minecraft.getInstance().getBlockColors().getColor(mimicBlock, world, pos, tintIndex);
			} catch (Exception var8) {
				return -1;
			}
		}
		return -1;
	}

	private static void bakeModels(ModelEvent.ModifyBakingResult event) {
		bindPaintedModel(event, Content.paintedTrim);
		bindPaintedModel(event, Content.invCablePainted);
		bindPaintedModel(event, Content.invCableConnectorPainted);
		bindPaintedModel(event, Content.invProxyPainted);
	}

	private static void bindPaintedModel(ModelEvent.ModifyBakingResult event, GameObject<? extends Block> block) {
		block.get().getStateDefinition().getPossibleStates().forEach(st -> {
			ModelResourceLocation resLoc = BlockModelShaper.stateToModelLocation(block.getId(), st);
			BakedModel parent = event.getModels().get(resLoc);
			if (parent != null && !(parent instanceof BakedPaintedModel))
				event.getModels().put(resLoc, new BakedPaintedModel(parent));
		});
	}

	private static void registerOverlays(RegisterGuiOverlaysEvent event) {
		event.registerAboveAll("configurator", (gui, graphics, partialTick, width, height) -> drawConfiguratorOverlay(graphics));
	}

	private static void onLogIn(ClientPlayerNetworkEvent.LoggingIn event) {
		clearWorldState();
	}

	private static void onLogOut(ClientPlayerNetworkEvent.LoggingOut event) {
		clearWorldState();
	}

	/** Nothing of the world just left may stay on the client. */
	private static void clearWorldState() {
		ItemLocatorClient.clear();
		FrameLabelsClient.clear();
	}

	private static boolean isLookingAtRemoteBlock(Minecraft mc, Player player) {
		if(!WirelessTerminalItem.isPlayerHolding(player))return false;
		HitResult hr = player.pick(ForgeMod.CONFIG.wirelessRange, 0f, true);
		if(!(hr instanceof BlockHitResult lookingAt) || hr.getType() != HitResult.Type.BLOCK)return false;
		return mc.level.getBlockState(lookingAt.getBlockPos()).is(StorageTags.REMOTE_ACTIVATE);
	}

	/** The wireless terminal draws its own outline of a remote terminal, so the vanilla one is skipped. */
	private static void renderHighlight(RenderHighlightEvent.Block event) {
		Minecraft mc = Minecraft.getInstance();
		if(mc.player != null && mc.level != null && isLookingAtRemoteBlock(mc, mc.player))event.setCanceled(true);
	}

	private static void renderLevel(RenderLevelStageEvent evt) {
		if(evt.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
			Minecraft mc = Minecraft.getInstance();
			Player player = mc.player;
			if(player == null || mc.level == null)return;
			PoseStack ms = evt.getPoseStack();

			if(isLookingAtRemoteBlock(mc, player)) {
				BlockHitResult lookingAt = rayTrace(player, ForgeMod.CONFIG.wirelessRange);
				BlockPos pos = lookingAt.getBlockPos();
				BlockState state = mc.level.getBlockState(pos);
				Vec3 renderPos = mc.gameRenderer.getMainCamera().getPosition();
				VertexConsumer buf = mc.renderBuffers().bufferSource().getBuffer(RenderType.lines());
				drawShapeOutline(ms, buf, state.getCollisionShape(player.level(), pos), pos.getX() - renderPos.x, pos.getY() - renderPos.y, pos.getZ() - renderPos.z, 1, 1, 1, 0.4f);
				mc.renderBuffers().bufferSource().endBatch(RenderType.lines());
			}
			drawConfiguratorOutline(ms);
		} else if(evt.getStage() == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
			ItemLocatorClient.render(evt.getPoseStack());
		}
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
			e.addRepositorySource(DarkMode.source(ModList.get().getModFileById(StorageMod.modid).getFile().findResource(DarkMode.PACK_PATH), ForgeModClient::darkMode));
		}
	}

	private static void clientTick(TickEvent.ClientTickEvent evt) {
		if (evt.phase == TickEvent.Phase.END)DarkMode.tick(Minecraft.getInstance());
		if (evt.phase == TickEvent.Phase.START || Minecraft.getInstance().player == null)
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

	/** Builder's Reach: the pick block key, right before vanilla looks for the picked item in the inventory. */
	private static void onPickBlockKey(InputEvent.InteractionKeyMappingTriggered event) {
		if (!event.isPickBlock())return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK)return;
		BlockState state = mc.level.getBlockState(hit.getBlockPos());
		if (state.isAir())return;
		ItemStack stack = state.getCloneItemStack(hit, mc.level, hit.getBlockPos(), mc.player);
		onPickBlock(mc.player, hit, stack);
	}

	/**
	 * Survival pick-block that will find nothing in the inventory: ask the server to pull the block
	 * from storage. Vanilla still runs afterwards (and does nothing, as it finds no slot).
	 */
	private static void onPickBlock(Player player, HitResult result, ItemStack stack) {
		if (stack.isEmpty() || !(result instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK)return;
		if (player.getAbilities().instabuild || player.isSpectator())return;
		if (!Config.get().buildersReachEnabled)return;
		if (player.getInventory().findSlotMatchingItem(stack) != -1)return;
		boolean hasTerminal = PlayerInvUtil.findItem(player, s -> s.getItem() instanceof WirelessTerminal && BoundTerminal.isBound(s), false, s -> true);
		if (!hasTerminal)return;
		NetworkHandler.pickFromStorage(hit);
	}

	private static void drawShapeOutline(PoseStack matrices, VertexConsumer vertexConsumer, VoxelShape voxelShape, double d, double e, double f, float g, float h, float i, float j) {
		PoseStack.Pose entry = matrices.last();
		voxelShape.forAllEdges((k, l, m, n, o, p) -> {
			float q = (float)(n - k);
			float r = (float)(o - l);
			float s = (float)(p - m);
			float t = Mth.sqrt(q * q + r * r + s * s);
			q /= t;
			r /= t;
			s /= t;
			vertexConsumer.vertex(entry.pose(), (float)(k + d), (float)(l + e), (float)(m + f)).color(g, h, i, j).normal(entry.normal(), q, r, s).endVertex();
			vertexConsumer.vertex(entry.pose(), (float)(n + d), (float)(o + e), (float)(p + f)).color(g, h, i, j).normal(entry.normal(), q, r, s).endVertex();
		});
	}

	private static ItemStack getConfigurator(Player player) {
		ItemStack stack = player.getItemInHand(InteractionHand.MAIN_HAND);
		if (!stack.is(Content.invConfig.get())) {
			stack = player.getItemInHand(InteractionHand.OFF_HAND);
		}
		return stack;
	}

	/** Where the player points for the terminal outline: the VR controller with Vivecraft. */
	private static BlockHitResult rayTrace(net.minecraft.world.entity.player.Player player, double maxDist) {
		if (com.obscura.storage.platform.Platform.vivecraft
				&& com.obscura.storage.platform.services.IVrIntegration.INSTANCE.rayTrace(maxDist, true) instanceof BlockHitResult vr)return vr;
		return (BlockHitResult) player.pick(maxDist, 0f, true);
	}

	private static void drawConfiguratorOutline(PoseStack matrices) {
		Minecraft mc = Minecraft.getInstance();
		Player player = mc.player;
		if (player == null || mc.level == null) {
			return;
		}

		ItemStack stack = getConfigurator(player);
		if (!stack.is(Content.invConfig.get())) {
			return;
		}

		// Frame Labels: aqua boxes around the labelled inventories nearby
		FrameLabelsClient.drawBoxes(matrices);

		ConfiguratorComponent state = ConfiguratorComponent.of(stack);
		if (!state.selecting() && !state.showInvBox()) {
			drawPaintedHighlights(matrices);
			return;
		}

		Vec3 renderPos = mc.gameRenderer.getMainCamera().getPosition();
		VertexConsumer buf = mc.renderBuffers().bufferSource().getBuffer(RenderType.lines());

		for (BlockPos pos : state.selection()) {
			double x = pos.getX() - renderPos.x;
			double y = pos.getY() - renderPos.y;
			double z = pos.getZ() - renderPos.z;
			LevelRenderer.renderLineBox(matrices, buf, x, y, z, x + 1, y + 1, z + 1, 1f, 1f, 1f, 0.4f);
		}

		VertexConsumer bufNd = mc.renderBuffers().bufferSource().getBuffer(CustomRenderTypes.linesNoDepth());

		if (state.massSelect() && mc.hitResult instanceof BlockHitResult hr) {
			BlockPos start = state.boxStart();
			BlockPos end = hr.getBlockPos();
			AABB bb = new AABB(
					Math.min(start.getX(), end.getX()),
					Math.min(start.getY(), end.getY()),
					Math.min(start.getZ(), end.getZ()),
					Math.max(start.getX(), end.getX()) + 1,
					Math.max(start.getY(), end.getY()) + 1,
					Math.max(start.getZ(), end.getZ()) + 1
					);
			bb = bb.move(-renderPos.x, -renderPos.y, -renderPos.z);
			LevelRenderer.renderLineBox(matrices, bufNd, bb, 1f, 1f, 0f, 0.4f);
		}

		if (state.isBound()) {
			double x = state.bound().getX() - renderPos.x;
			double y = state.bound().getY() - renderPos.y;
			double z = state.bound().getZ() - renderPos.z;
			LevelRenderer.renderLineBox(matrices, bufNd, x, y, z, x + 1, y + 1, z + 1, 1f, 0f, 0f, 1f);
		}

		mc.renderBuffers().bufferSource().endBatch();
	}

	/** Outlines the real shape of painted and framed blocks near the player, so they can be found while configuring. */
	private static void drawPaintedHighlights(PoseStack matrices) {
		Minecraft mc = Minecraft.getInstance();
		Player player = mc.player;
		VertexConsumer buf = mc.renderBuffers().bufferSource().getBuffer(CustomRenderTypes.linesNoDepth());
		Vec3 renderPos = mc.gameRenderer.getMainCamera().getPosition();

		BlockPos.betweenClosedStream(new AABB(player.blockPosition()).inflate(7)).forEach(pos -> {
			double dist = renderPos.distanceToSqr(pos.getX(), pos.getY(), pos.getZ());
			if (dist > 49)return;

			BlockState state = mc.level.getBlockState(pos);
			if (state.getBlock() instanceof IConfiguratorHighlight h) {
				VoxelShape shape = h.getHighlightShape(state, mc.level, pos);
				int color = h.getHighlightColor();
				float a = 1f;
				if (dist > 25) {
					a = 1f - ((float) ((dist - 25) / 24f));
				}

				drawShapeOutline(matrices, buf, shape,
						pos.getX() - renderPos.x, pos.getY() - renderPos.y, pos.getZ() - renderPos.z,
						FastColor.ARGB32.red(color) / 255f, FastColor.ARGB32.green(color) / 255f, FastColor.ARGB32.blue(color) / 255f,
						a);
			}
		});
		mc.renderBuffers().bufferSource().endBatch(CustomRenderTypes.linesNoDepth());
	}

	private static void drawConfiguratorOverlay(GuiGraphics graphics) {
		Minecraft mc = Minecraft.getInstance();
		Player player = mc.player;
		if (player == null || mc.screen != null || mc.options.hideGui) {
			return;
		}

		ItemStack stack = getConfigurator(player);
		if (!stack.is(Content.invConfig.get())) {
			return;
		}

		ConfiguratorComponent state = ConfiguratorComponent.of(stack);
		List<Component> messages = new ArrayList<>();
		Component leftClk = Component.keybind("key.attack").withStyle(ChatFormatting.GREEN);
		Component rightClk = Component.keybind("key.use").withStyle(ChatFormatting.GREEN);
		Component shift = Component.keybind("key.sneak").withStyle(ChatFormatting.GREEN);

		if (state.isBound()) {
			int x = state.bound().getX();
			int y = state.bound().getY();
			int z = state.bound().getZ();
			if (player.distanceToSqr(x, y, z) < 64 * 64) {
				Component lookingAt = null;
				BlockState bs = mc.level.getBlockState(state.bound());
				ItemStack item = bs.getBlock().getCloneItemStack(mc.level, state.bound(), bs);
				if (!item.isEmpty()) {
					lookingAt = item.getHoverName();
				}
				if (lookingAt == null)lookingAt = Component.literal("?");
				if (mc.showOnlyReducedInfo()) {
					messages.add(Component.translatable("tooltip.simple_storage_remastered.config_overlay.block_alt", lookingAt));
				} else {
					messages.add(Component.translatable("tooltip.simple_storage_remastered.config_overlay.block", x, y, z));
					messages.add(lookingAt);
				}
				if (state.selecting()) {
					if (state.massSelect()) {
						messages.add(Component.translatable("tooltip.simple_storage_remastered.config_overlay.mass_select").withStyle(ChatFormatting.GOLD));
						messages.add(Component.translatable("tooltip.simple_storage_remastered.config_overlay.mass_select.finish", leftClk));
						messages.add(Component.translatable("tooltip.simple_storage_remastered.config_overlay.mass_select.abort", shift, leftClk));
					} else {
						messages.add(Component.translatable("tooltip.simple_storage_remastered.config_overlay.select").withStyle(ChatFormatting.GOLD));
						messages.add(Component.translatable("tooltip.simple_storage_remastered.config_overlay.select.single", rightClk));
						messages.add(Component.translatable("tooltip.simple_storage_remastered.config_overlay.select.finish", rightClk));
						messages.add(Component.translatable("tooltip.simple_storage_remastered.config_overlay.select.start_mass", leftClk));
					}
				}
			} else {
				messages.add(Component.translatable("tooltip.simple_storage_remastered.config_overlay.too_far"));
			}
		} else {
			messages.add(Component.translatable("tooltip.simple_storage_remastered.config_overlay.configure", rightClk));
			messages.add(Component.translatable("tooltip.simple_storage_remastered.config_overlay.show", leftClk));
		}

		// Frame Labels: the label of the inventory looked at
		FrameLabelsClient.appendHud(mc, messages);

		if (!messages.isEmpty()) {
			graphics.renderTooltip(mc.font, messages, Optional.empty(), 5, 25);
		}
	}

	private static void getTooltip(ItemTooltipEvent evt) {
		Collections.addAll(evt.getToolTip(), StorageModClient.tooltipExt);
	}
}
