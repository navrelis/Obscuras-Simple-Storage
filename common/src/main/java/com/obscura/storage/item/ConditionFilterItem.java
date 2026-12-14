package com.obscura.storage.item;

import net.minecraft.world.item.component.TooltipDisplay;
import java.util.function.Consumer;
import com.obscura.storage.platform.RegistryIds;
import net.minecraft.world.InteractionResult;
import com.obscura.storage.components.StackData;
import java.util.Objects;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import com.obscura.storage.client.ClientUtil;
import com.obscura.storage.components.ConditionFilterComponent;
import com.obscura.storage.inventory.filter.ConditionFilter;
import com.obscura.storage.inventory.filter.ItemFilter;
import com.obscura.storage.menu.ConditionFilterMenu;
import com.obscura.storage.migration.LegacyItemComponents;
import com.obscura.storage.util.BlockFaceReference;
import com.obscura.storage.util.FilterCondition;

public class ConditionFilterItem extends Item implements IItemFilter, ListTooltip , VerifiesComponents {

	/** Settings saved by the 1.20.1 builds (custom data) move to their components, see LegacyItemComponents. */
	@Override
	public void verifyComponentsAfterLoad(ItemStack stack) {
		LegacyItemComponents.onLoad(stack);
	}

	public ConditionFilterItem() {
		super(RegistryIds.item().stacksTo(1));
	}

	@Override
	public void appendTooltip(ItemStack itemStack, TooltipContext tooltipContext, List<Component> tooltip,
			TooltipFlag tooltipFlag) {
		ClientUtil.tooltip("condition_filter", tooltip);
		ConditionFilterComponent c = Objects.requireNonNullElse(StackData.get(itemStack, StackData.CONDITION_FILTER), ConditionFilterComponent.EMPTY);
		if (c.isEmpty()) {
			tooltip.add(Component.translatable("tooltip.simple_storage_remastered.condition_filter.none").withStyle(ChatFormatting.RED));
			return;
		}
		Component req = names(c, ConditionFilterComponent.STATE_REQUIRED);
		Component exc = names(c, ConditionFilterComponent.STATE_EXCLUDED);
		if (req != null && exc != null) {
			tooltip.add(Component.translatable("tooltip.simple_storage_remastered.condition_filter.requires_excludes", req, exc).withStyle(ChatFormatting.GRAY));
		} else if (req != null) {
			tooltip.add(Component.translatable("tooltip.simple_storage_remastered.condition_filter.requires", req).withStyle(ChatFormatting.GRAY));
		} else {
			tooltip.add(Component.translatable("tooltip.simple_storage_remastered.condition_filter.excludes", exc).withStyle(ChatFormatting.GRAY));
		}
	}

	/** Comma separated names of the conditions in the given state, or null if there are none. */
	private static Component names(ConditionFilterComponent c, int state) {
		List<Component> list = new ArrayList<>();
		for (int i = 0; i < FilterCondition.COUNT; i++) {
			if (c.getState(i) == state)list.add(Component.translatable(FilterCondition.byIndex(i).nameKey()));
		}
		if (list.isEmpty())return null;
		var out = Component.empty();
		for (int i = 0; i < list.size(); i++) {
			if (i > 0)out.append(", ");
			out.append(list.get(i));
		}
		return out;
	}

	@Override
	public ItemFilter createFilter(BlockFaceReference face, ItemStack stack) {
		return new ConditionFilter(face, stack);
	}

	@Override
	public InteractionResult use(Level world, Player player, InteractionHand hand) {
		ItemStack is = player.getItemInHand(hand);
		openGui(is, player, () -> player.getItemInHand(hand).getItem() == this, null);
		return InteractionResult.SUCCESS;
	}

	@Override
	public void openGui(ItemStack is, Player player, BooleanSupplier isValid, Runnable refresh) {
		player.openMenu(new SimpleMenuProvider((id, pi, pl) -> new ConditionFilterMenu(id, pi, is, isValid, refresh), is.getHoverName()));
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
		ListTooltip.add(this, stack, context, out, flag);
	}
}
