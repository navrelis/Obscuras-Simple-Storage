package com.obscura.storage.block;

import com.obscura.storage.item.ListTooltip;
import com.obscura.storage.platform.RegistryIds;
import javax.annotation.Nullable;
import net.minecraft.world.level.redstone.Orientation;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;

import com.mojang.serialization.MapCodec;
import com.obscura.storage.block.entity.FluidConnectorBlockEntity;
import com.obscura.storage.client.ClientUtil;
import com.obscura.storage.inventory.InventoryCableNetwork;
import com.obscura.storage.util.TickerUtil;

/** Connects the touching fluid tanks to the network, see {@link FluidConnectorBlockEntity}. */
public class FluidConnectorBlock extends BaseEntityBlock implements IInventoryCable, ListTooltip {
	public static final MapCodec<FluidConnectorBlock> CODEC = simpleCodec(properties -> new FluidConnectorBlock());

	public FluidConnectorBlock() {
		super(RegistryIds.block().mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(3));
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new FluidConnectorBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
		return TickerUtil.createTicker(world, false, true);
	}

	@Override
	public RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	public void appendTooltip(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		ClientUtil.tooltip("fluid_connector", tooltip);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof FluidConnectorBlockEntity te) {
			player.displayClientMessage(Component.translatable("chat.simple_storage_remastered.fluid_connector.tanks", te.getTankCount(), te.getNetwork().tankCount()), true);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		return CODEC;
	}

	@Override
	public void destroy(LevelAccessor level, BlockPos pos, BlockState state) {
		if (level instanceof ServerLevel l)InventoryCableNetwork.getNetwork(l).markNodeInvalid(pos);
	}

	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation fromPos, boolean moving) {
		super.neighborChanged(state, level, pos, block, fromPos, moving);
		if (!level.isClientSide()) {
			InventoryCableNetwork.getNetwork(level).onNeighborChanged(pos, block);
			if (level.getBlockEntity(pos) instanceof FluidConnectorBlockEntity be)be.requestRescan();
		}
	}

	public void onNeighborChange(BlockState state, LevelReader level, BlockPos pos, BlockPos neighbor) {
		if (level instanceof ServerLevel l)InventoryCableNetwork.getNetwork(l).onNeighborChanged(pos, false, neighbor);
	}
}
