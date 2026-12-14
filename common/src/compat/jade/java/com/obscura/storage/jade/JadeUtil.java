package com.obscura.storage.jade;

import snownee.jade.impl.ui.StyledElement;
import snownee.jade.api.ui.ColorPalette;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import snownee.jade.api.BlockAccessor;
import snownee.jade.api.ITooltip;
import snownee.jade.api.ui.BoxStyle;
import snownee.jade.api.ui.Element;
import snownee.jade.api.ui.JadeUI;
import snownee.jade.api.view.ProgressView;

public class JadeUtil {

	// The elements stay in this class: they are client classes, and a dedicated server must be able to load the providers
	public static void addUsageBar(ITooltip tooltip, float used) {
		tooltip.add(JadeUI.progress(new ProgressView(ProgressView.Part.of(used, 0xFF8e691d), null, JadeUI.progressStyle(), BoxStyle.nestedBox())));
	}

	public static void addFilterInfo(ITooltip tooltip, BlockAccessor accessor, ItemStack f) {
		if (accessor.showDetails()) {
			ITooltip t = JadeUI.tooltip();

			Element icon = JadeUI.item(f, 1f).size(18, 18).offset(0, -1);
			icon.narration(Component.empty());
			t.add(icon);
			f.getTooltipLines(TooltipContext.of(accessor.getLevel()), accessor.getPlayer(), TooltipFlag.Default.NORMAL).forEach(t::add);

			// A red frame without a background
			BoxStyle b = new BoxStyle(Optional.empty(), ColorPalette.DEFAULT, Optional.empty(), 1, Optional.empty(), Optional.empty(), false) {
				@Override
				public void render(GuiGraphicsExtractor g, StyledElement element, float x, float y, float width, float height, float alpha) {
					g.outline(Math.round(x), Math.round(y), Math.round(width), Math.round(height), 0xFFFF0000);
				}
			};
			tooltip.add(JadeUI.box(t, b));
		} else {
			tooltip.add(Component.translatable("tooltip.simple_storage_remastered.block_filter.item", f.getHoverName()));
		}
	}
}
