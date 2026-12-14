package com.obscura.storage.item;

import net.minecraft.world.item.component.TooltipDisplay;
import java.util.function.Consumer;
import com.obscura.storage.platform.RegistryIds;
import com.obscura.storage.components.StackData;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import com.obscura.storage.block.IPaintable;
import com.obscura.storage.client.ClientUtil;
import com.obscura.storage.migration.LegacyItemComponents;

public class PaintKitItem extends Item implements ListTooltip , VerifiesComponents {

	/** Settings saved by the 1.20.1 builds (custom data) move to their components, see LegacyItemComponents. */
	@Override
	public void verifyComponentsAfterLoad(ItemStack stack) {
		LegacyItemComponents.onLoad(stack);
	}

	public PaintKitItem() {
		super(RegistryIds.item().durability(100));
	}

	@Override
	public void appendTooltip(ItemStack itemStack, TooltipContext tooltipContext, List<Component> tooltip,
			TooltipFlag tooltipFlag) {
		ClientUtil.tooltip("paint_kit", tooltip);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		if(!context.getLevel().isClientSide()) {
			if(context.isSecondaryUseActive()) {
				BlockState state = context.getLevel().getBlockState(context.getClickedPos());
				BlockEntity tile = context.getLevel().getBlockEntity(context.getClickedPos());
				if(tile == null && state.canOcclude() && Block.isShapeFullBlock(state.getShape(context.getLevel(), context.getClickedPos()))) {
					ItemStack is = context.getItemInHand();
					StackData.apply(is, StackData.PAINT, state);
				}
				return InteractionResult.SUCCESS;
			} else {
				BlockState state = context.getLevel().getBlockState(context.getClickedPos());
				ItemStack is = context.getItemInHand();
				if (state.getBlock() instanceof IPaintable) {
					BlockState st = StackData.get(is, StackData.PAINT);
					if (st != null) {
						if(((IPaintable)state.getBlock()).paint(context.getLevel(), context.getClickedPos(), st)) {
							Player playerentity = context.getPlayer();
							context.getLevel().playSound(playerentity, context.getClickedPos(), SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
							if(playerentity != null) {
								is.hurtAndBreak(1, context.getPlayer(), context.getHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
								if(is.isEmpty()) {
									playerentity.setItemInHand(context.getHand(), new ItemStack(Items.BUCKET));
								}
							}
						}
						return InteractionResult.SUCCESS;
					}
				}
			}
		} else {
			BlockState state = context.getLevel().getBlockState(context.getClickedPos());
			if(context.isSecondaryUseActive())return InteractionResult.SUCCESS;
			if(state.getBlock() instanceof IPaintable) {
				return InteractionResult.SUCCESS;
			}
		}
		return super.useOn(context);
	}

	@Override
	public Component getName(ItemStack is) {
		MutableComponent tc = (MutableComponent) super.getName(is);
		BlockState st = StackData.get(is, StackData.PAINT);
		if (st != null) {
			tc.append(" (");
			tc.append(st.getBlock().getName().withStyle(ChatFormatting.GREEN));
			tc.append(")");
		}
		return tc;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
		ListTooltip.add(this, stack, context, out, flag);
	}
}
