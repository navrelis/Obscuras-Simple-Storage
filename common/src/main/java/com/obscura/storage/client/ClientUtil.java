package com.obscura.storage.client;

import net.minecraft.client.renderer.SubmitNodeCollector;
import java.nio.FloatBuffer;
import org.lwjgl.sdl.SDLMouse;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import com.obscura.storage.components.StackData;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import com.obscura.storage.Config;
import com.obscura.storage.Content;
import com.obscura.storage.StorageTags;
import com.obscura.storage.block.IConfiguratorHighlight;
import com.obscura.storage.item.WirelessTerminalItem;
import com.obscura.storage.platform.Platform;
import com.obscura.storage.platform.services.IVrIntegration;
import com.obscura.storage.util.ComponentJoiner;

public class ClientUtil {

	public static void tooltip(String key, List<Component> tooltip, Object... args) {
		tooltip(key, true, tooltip, args);
	}

	public static void tooltip(String key, boolean addShift, List<Component> tooltip, Object... args) {
		if(Minecraft.getInstance().hasShiftDown()) {
			String[] sp = Component.translatable("tooltip.simple_storage_remastered." + key, args).getString().split("\\\\");
			for (int i = 0; i < sp.length; i++) {
				tooltip.add(Component.literal(sp[i]));
			}
		} else if(addShift) {
			tooltip.add(Component.translatable("tooltip.simple_storage_remastered.hold_shift_for_info").withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
		}
	}

	private static Component[] tooltipExt = new Component[0];
	public static void setTooltip(Component... string) {
		tooltipExt = string;
	}

	public static void collectExtraTooltips(ItemStack stack, List<Component> toolip) {
		Collections.addAll(toolip, tooltipExt);
	}

	public static void drawTerminalOutline(PoseStack ps, SubmitNodeCollector out) {
		Minecraft mc = Minecraft.getInstance();
		Player player = mc.player;
		if (player == null)
			return;

		if (!WirelessTerminalItem.isPlayerHolding(player))
			return;

		BlockHitResult lookingAt = rayTrace(player, Config.get().wirelessRange, true);
		BlockState state = mc.level.getBlockState(lookingAt.getBlockPos());
		if(state.is(StorageTags.REMOTE_ACTIVATE)) {
			BlockPos pos = lookingAt.getBlockPos();
			Vec3 renderPos = mc.gameRenderer.mainCamera().position();
			VoxelShape shape = state.getOcclusionShape();
			out.submitCustomGeometry(ps, RenderTypes.linesTranslucent(), (pose, buf) -> drawShape(pose, buf, shape, pos.getX() - renderPos.x, pos.getY() - renderPos.y, pos.getZ() - renderPos.z, 1, 1, 1, 0.4f));
		}
	}

	private static BlockHitResult rayTrace(Player player, double maxDist, boolean hitFluids) {
		if (Platform.vivecraft) {
			var vr = IVrIntegration.INSTANCE.rayTrace(maxDist, hitFluids);
			if (vr != null)return (BlockHitResult) vr;
		}
		return (BlockHitResult) player.pick(maxDist, 0f, hitFluids);
	}

	public static void drawConfiguratorOutline(PoseStack ps, SubmitNodeCollector out) {
		Minecraft mc = Minecraft.getInstance();
		Player player = mc.player;
		if (player == null)
			return;

		ItemStack is = player.getItemInHand(InteractionHand.MAIN_HAND);
		if (!is.is(Content.invConfig.get()))is = player.getItemInHand(InteractionHand.OFF_HAND);
		if (!is.is(Content.invConfig.get()))return;

		// Frame Labels: aqua boxes around the labelled inventories nearby
		FrameLabelsClient.drawBoxes(ps, out);

		var c = StackData.get(is, StackData.CONFIGURATOR);
		if(!c.selecting() && !c.showInvBox()) {
			drawPaintedHighlights(ps, out);
			return;
		}

		Vec3 renderPos = mc.gameRenderer.mainCamera().position();
		for (var pos : c.selection()) {
			double x = pos.getX() - renderPos.x;
			double y = pos.getY() - renderPos.y;
			double z = pos.getZ() - renderPos.z;

			out.submitCustomGeometry(ps, RenderTypes.linesTranslucent(), (pose, buf) -> lineBox(pose, buf, x, y, z, x + 1, y + 1, z + 1, 1, 1, 1, 0.4f));
		}

		if (c.massSelect() && mc.hitResult instanceof BlockHitResult hr) {
			int sx = c.boxStart().getX();
			int sy = c.boxStart().getY();
			int sz = c.boxStart().getZ();

			AABB bb = AABB.encapsulatingFullBlocks(new BlockPos(sx, sy, sz), hr.getBlockPos());
			AABB box = bb.move(-renderPos.x, -renderPos.y, -renderPos.z);
			out.submitCustomGeometry(ps, CustomRenderTypes.linesNoDepth(), (pose, buf) -> lineBox(pose, buf, box, 1, 1, 0, 0.4f));
		}

		if (c.isBound()) {
			double x = c.bound().getX() - renderPos.x;
			double y = c.bound().getY() - renderPos.y;
			double z = c.bound().getZ() - renderPos.z;

			out.submitCustomGeometry(ps, CustomRenderTypes.linesNoDepth(), (pose, buf) -> lineBox(pose, buf, x, y, z, x + 1, y + 1, z + 1, 1f, 0, 0, 1f));
		}
	}

	private static void drawPaintedHighlights(PoseStack ps, SubmitNodeCollector out) {
		Minecraft mc = Minecraft.getInstance();
		Player player = mc.player;
		Vec3 renderPos = mc.gameRenderer.mainCamera().position();

		BlockPos.betweenClosedStream(new AABB(player.blockPosition()).inflate(7)).forEach(pos -> {
			double dist = renderPos.distanceToSqr(pos.getX(), pos.getY(), pos.getZ());
			if (dist > 49)return;

			var state = mc.level.getBlockState(pos);
			if (state.getBlock() instanceof IConfiguratorHighlight h) {
				var shape = h.getHighlightShape(state, mc.level, pos);
				int color = h.getHighlightColor();
				float a = 1f;
				if (dist > 25) {
					a = 1f - ((float) ((dist - 25) / 24f));
				}

				float alpha = a;
				out.submitCustomGeometry(ps, CustomRenderTypes.linesNoDepth(), (pose, buf) -> drawShape(pose, buf, shape,
						pos.getX() - renderPos.x, pos.getY() - renderPos.y, pos.getZ() - renderPos.z,
						ARGB.red(color) / 255f, ARGB.green(color) / 255f, ARGB.blue(color) / 255f,
						alpha));
			}
		});
	}

	static void lineBox(PoseStack.Pose pose, VertexConsumer buf, AABB box, float r, float g, float b, float a) {
		drawShape(pose, buf, Shapes.create(box), 0, 0, 0, r, g, b, a);
	}

	static void lineBox(PoseStack.Pose pose, VertexConsumer buf, double x1, double y1, double z1, double x2, double y2, double z2, float r, float g, float b, float a) {
		lineBox(pose, buf, new AABB(x1, y1, z1, x2, y2, z2), r, g, b, a);
	}

	private static void drawShape(PoseStack.Pose entry, VertexConsumer vertexConsumer, VoxelShape voxelShape, double d, double e, double f, float g, float h, float i, float j) {
		float width = Minecraft.getInstance().getWindow().getAppropriateLineWidth();
		voxelShape.forAllEdges((k, l, m, n, o, p) -> {
			float q = (float)(n - k);
			float r = (float)(o - l);
			float s = (float)(p - m);
			float t = Mth.sqrt(q * q + r * r + s * s);
			q /= t;
			r /= t;
			s /= t;
			vertexConsumer.addVertex(entry.pose(), (float)(k + d), (float)(l + e), (float)(m + f)).setColor(g, h, i, j).setNormal(entry, q, r, s).setLineWidth(width);
			vertexConsumer.addVertex(entry.pose(), (float)(n + d), (float)(o + e), (float)(p + f)).setColor(g, h, i, j).setNormal(entry, q, r, s).setLineWidth(width);
		});
	}

	public static Component multilineTooltip(String text, Object... objects) {
		return Arrays.stream(I18n.get(text, objects).split("\\\\")).map(Component::literal).collect(ComponentJoiner.joining(Component.empty(), Component.literal("\n")));
	}

	public static void drawConfiguratorOverlay(GuiGraphicsExtractor gr) {
		Minecraft mc = Minecraft.getInstance();
		Player player = mc.player;
		if (player == null || mc.gui.screen() != null)
			return;

		ItemStack is = player.getItemInHand(InteractionHand.MAIN_HAND);
		if (!is.is(Content.invConfig.get()))is = player.getItemInHand(InteractionHand.OFF_HAND);
		if (!is.is(Content.invConfig.get()))return;

		List<Component> messages = new ArrayList<>();
		Component leftClk = Component.keybind("key.attack").withStyle(ChatFormatting.GREEN);
		Component rightClk = Component.keybind("key.use").withStyle(ChatFormatting.GREEN);
		Component shift = Component.keybind("key.sneak").withStyle(ChatFormatting.GREEN);

		var c = StackData.get(is, StackData.CONFIGURATOR);
		if (c.isBound()) {
			int x = c.bound().getX();
			int y = c.bound().getY();
			int z = c.bound().getZ();
			BlockPos pos = new BlockPos(x, y, z);
			if (mc.player.distanceToSqr(x, y, z) < 64*64) {
				Component lookingAt = null;
				if (mc.hitResult != null) {
					var item = Platform.getCloneItemStack(mc.level, mc.hitResult, pos, player);
					if (!item.isEmpty()) {
						lookingAt = item.getHoverName();
					}
				}
				if (lookingAt == null)lookingAt = Component.literal("?");
				if (mc.showOnlyReducedInfo()) {
					messages.add(Component.translatable("tooltip.simple_storage_remastered.config_overlay.block_alt", lookingAt));
				} else {
					messages.add(Component.translatable("tooltip.simple_storage_remastered.config_overlay.block", x, y, z));
					messages.add(lookingAt);
				}
				if (c.selecting()) {
					if (c.massSelect()) {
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
			gr.tooltip(mc.font, messages.stream().map(m -> ClientTooltipComponent.create(m.getVisualOrderText())).toList(),
					5, 25, DefaultTooltipPositioner.INSTANCE, null, false);
		}
	}

	// SDL numbers the buttons left 1, middle 2, right 3; the screens (and the container slot clicks) use left 0, right 1, middle 2
	public static int button(int button) {
		return switch (button) {
			case InputConstants.MOUSE_BUTTON_LEFT -> 0;
			case InputConstants.MOUSE_BUTTON_RIGHT -> 1;
			case InputConstants.MOUSE_BUTTON_MIDDLE -> 2;
			default -> button - 1;
		};
	}

	public static boolean isLeftMouseDown() {
		return (SDLMouse.SDL_GetMouseState((FloatBuffer) null, null) & SDLMouse.SDL_BUTTON_LMASK) != 0;
	}
}
