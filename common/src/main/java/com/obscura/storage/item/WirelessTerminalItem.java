package com.obscura.storage.item;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import com.obscura.storage.components.WorldPos;
import com.obscura.storage.components.StackData;
import com.obscura.storage.Config;
import com.obscura.storage.compat.opac.OpacCompat;
import com.obscura.storage.Content;
import com.obscura.storage.StorageModClient;
import com.obscura.storage.StorageTags;
import com.obscura.storage.platform.Platform;

public class WirelessTerminalItem extends Item implements WirelessTerminal {

	public WirelessTerminalItem() {
		super(Platform.itemProperties().stacksTo(1));
	}

	@Override
	public void appendHoverText(ItemStack stack, Level worldIn, List<Component> tooltip, TooltipFlag flagIn) {
		StorageModClient.tooltip("wireless_terminal", tooltip, Config.get().wirelessRange);
		if (Config.get().buildersReachEnabled)
			StorageModClient.tooltip("wireless_terminal.pick_block", false, tooltip);
		WorldPos bound = StackData.get(stack, StackData.BOUND_POS);
		if(bound != null) {
			int x = bound.pos().getX();
			int y = bound.pos().getY();
			int z = bound.pos().getZ();
			String dim = bound.dim() == null ? "" : bound.dim().location().toString();
			tooltip.add(Component.translatable("tooltip.simple_storage_remastered.wireless_terminal.bound", x, y, z, dim));
		}
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level worldIn, Player playerIn, InteractionHand handIn) {
		ItemStack held = playerIn.getItemInHand(handIn);
		if(BoundTerminal.isBound(held)) {
			InteractionResult bound = activateBoundTerminal(worldIn, held, playerIn, handIn);
			if(bound != InteractionResult.PASS) {
				return new InteractionResultHolder<>(bound, playerIn.getItemInHand(handIn));
			}
		}
		BlockHitResult lookingAt = (BlockHitResult) playerIn.pick(Config.get().wirelessRange, 0f, true);
		BlockState state = worldIn.getBlockState(lookingAt.getBlockPos());
		if(state.is(StorageTags.REMOTE_ACTIVATE)) {
			InteractionResult r = Platform.checkUse(worldIn, lookingAt, playerIn, handIn);
			if(r == null)r = state.use(worldIn, playerIn, handIn, lookingAt);
			return new InteractionResultHolder<>(r, playerIn.getItemInHand(handIn));
		} else {
			return super.use(worldIn, playerIn, handIn);
		}
	}

	@Override
	public InteractionResult useOn(UseOnContext c) {
		if(c.isSecondaryUseActive()) {
			if(!c.getLevel().isClientSide) {
				BlockPos pos = c.getClickedPos();
				BlockState state = c.getLevel().getBlockState(pos);
				if(state.is(StorageTags.REMOTE_ACTIVATE)) {
					ItemStack stack = c.getItemInHand();
					// Not to a terminal in an Open Parties and Claims claim the player may not use
					if(c.getPlayer() != null && !OpacCompat.checkInteract(c.getPlayer(), c.getLevel(), pos, stack))
						return InteractionResult.FAIL;
					StackData.set(stack, StackData.BOUND_POS, new WorldPos(c.getLevel().dimension(), pos));
					if(c.getPlayer() != null)
						c.getPlayer().displayClientMessage(Component.translatable("chat.simple_storage_remastered.terminal_bound"), true);
					return InteractionResult.SUCCESS;
				}
			} else
				return InteractionResult.CONSUME;
		}
		return InteractionResult.PASS;
	}

	private static InteractionResult activateBoundTerminal(Level worldIn, ItemStack stack, Player playerIn, InteractionHand handIn) {
		if(worldIn.isClientSide)return InteractionResult.CONSUME;
		BoundTerminal t = BoundTerminal.resolve(playerIn, stack);
		switch (t.status()) {
		case OK:
			return t.open(playerIn, handIn);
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
		if(BoundTerminal.isBound(t)) {
			activateBoundTerminal(sender.level, t, sender, InteractionHand.MAIN_HAND);
		}
	}

	@Override
	public boolean canOpen(ItemStack t) {
		return BoundTerminal.isBound(t);
	}

	@Override
	public boolean isInRange(Player player, ItemStack stack, Level termLevel, BlockPos pos) {
		if (player.level.dimension() != termLevel.dimension())return false;
		double distSq = player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
		int range = Config.get().wirelessRange;
		return distSq <= (double) range * range;
	}
}
