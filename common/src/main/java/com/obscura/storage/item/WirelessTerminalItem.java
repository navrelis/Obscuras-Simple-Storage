package com.obscura.storage.item;

import net.minecraft.world.item.component.TooltipDisplay;
import java.util.function.Consumer;
import com.obscura.storage.platform.RegistryIds;
import com.obscura.storage.components.StackData;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import com.obscura.storage.Config;
import com.obscura.storage.Content;
import com.obscura.storage.compat.opac.OpacCompat;
import com.obscura.storage.StorageTags;
import com.obscura.storage.client.ClientUtil;
import com.obscura.storage.components.WorldPos;
import com.obscura.storage.migration.LegacyItemComponents;
import com.obscura.storage.platform.Platform;

public class WirelessTerminalItem extends Item implements WirelessTerminal, ListTooltip , VerifiesComponents {

	/** Settings saved by the 1.20.1 builds (custom data) move to their components, see LegacyItemComponents. */
	@Override
	public void verifyComponentsAfterLoad(ItemStack stack) {
		LegacyItemComponents.onLoad(stack);
	}

	public WirelessTerminalItem() {
		super(RegistryIds.item().stacksTo(1));
	}

	@Override
	public void appendTooltip(ItemStack itemStack, TooltipContext tooltipContext, List<Component> tooltip,
			TooltipFlag tooltipFlag) {
		ClientUtil.tooltip("wireless_terminal", tooltip, Config.get().wirelessRange);
		if (Config.get().buildersReachEnabled)
			ClientUtil.tooltip("wireless_terminal.pick_block", false, tooltip);
		WorldPos pos = StackData.get(itemStack, StackData.BOUND_POS);
		if(pos != null) {
			int x = pos.pos().getX();
			int y = pos.pos().getY();
			int z = pos.pos().getZ();
			String dim = pos.dim().identifier().toString();
			tooltip.add(Component.translatable("tooltip.simple_storage_remastered.wireless_terminal.bound", x, y, z, dim));
		}
	}

	@Override
	public InteractionResult use(Level worldIn, Player playerIn, InteractionHand handIn) {
		ItemStack held = playerIn.getItemInHand(handIn);
		WorldPos bound = StackData.get(held, StackData.BOUND_POS);
		if(bound != null) {
			InteractionResult r = activateBoundTerminal(worldIn, held, playerIn);
			if(r != InteractionResult.PASS) {
				return r;
			}
		}
		BlockHitResult lookingAt = (BlockHitResult) playerIn.pick(Config.get().wirelessRange, 0f, true);
		BlockState state = worldIn.getBlockState(lookingAt.getBlockPos());
		if(state.is(StorageTags.REMOTE_ACTIVATE)) {
			InteractionResult r = Platform.checkUse(worldIn, lookingAt, playerIn, handIn);
			if(r == null)r = state.useWithoutItem(worldIn, playerIn, lookingAt);
			return r;
		} else {
			return super.use(worldIn, playerIn, handIn);
		}
	}

	@Override
	public InteractionResult useOn(UseOnContext c) {
		if(c.isSecondaryUseActive()) {
			if(!c.getLevel().isClientSide()) {
				BlockPos pos = c.getClickedPos();
				BlockState state = c.getLevel().getBlockState(pos);
				if(state.is(StorageTags.REMOTE_ACTIVATE)) {
					ItemStack stack = c.getItemInHand();
					// Not to a terminal in an Open Parties and Claims claim the player may not use
					if(c.getPlayer() != null && !OpacCompat.checkInteract(c.getPlayer(), c.getLevel(), pos, stack))
						return InteractionResult.FAIL;
					StackData.apply(stack, StackData.BOUND_POS, new WorldPos(c.getLevel().dimension(), pos));
					if(c.getPlayer() != null)
						c.getPlayer().displayClientMessage(Component.translatable("chat.simple_storage_remastered.terminal_bound"), true);
					return InteractionResult.SUCCESS;
				}
			} else
				return InteractionResult.CONSUME;
		}
		return InteractionResult.PASS;
	}

	private static InteractionResult activateBoundTerminal(Level worldIn, ItemStack stack, Player playerIn) {
		if(worldIn.isClientSide())return InteractionResult.CONSUME;
		BoundTerminal t = BoundTerminal.resolve(playerIn, stack);
		switch (t.status()) {
		case OK:
			return t.open(playerIn);
		case NOT_BOUND:
			return InteractionResult.PASS;
		default:
			t.showMessage(playerIn);
			return InteractionResult.FAIL;
		}
	}

	public static boolean isPlayerHolding(Player player) {
		return player.getMainHandItem().getItem() == Content.wirelessTerminal.get() ||
				player.getOffhandItem().getItem() == Content.wirelessTerminal.get();
	}

	@Override
	public int getRange(Player pl, ItemStack stack) {
		return Config.get().wirelessRange;
	}

	@Override
	public void open(Player sender, ItemStack t) {
		WorldPos bound = StackData.get(t, StackData.BOUND_POS);
		if(bound != null) {
			activateBoundTerminal(sender.level(), t, sender);
		}
	}

	@Override
	public boolean canOpen(ItemStack t) {
		return StackData.get(t, StackData.BOUND_POS) != null;
	}

	@Override
	public boolean isInRange(Player player, ItemStack stack, Level termLevel, BlockPos pos) {
		if (player.level().dimension() != termLevel.dimension())return false;
		double distSq = player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
		int range = Config.get().wirelessRange;
		return distSq <= (double) range * range;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
		ListTooltip.add(this, stack, context, out, flag);
	}
}
