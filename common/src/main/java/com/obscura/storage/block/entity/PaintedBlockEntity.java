package com.obscura.storage.block.entity;

import net.minecraft.core.HolderGetter;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap.Builder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import com.obscura.storage.Content;
import com.obscura.storage.block.FramedInventoryCableBlock;
import com.obscura.storage.migration.LegacyData;
import com.obscura.storage.util.ValueTags;
import com.obscura.storage.platform.PlatformBlockEntity;

public class PaintedBlockEntity extends PlatformBlockEntity {
	private BlockState blockState;
	/** Loaded from data of the 1.20.1 builds: a framed cable works its connections out again, see onLoad. */
	private boolean legacyConnections;

	public PaintedBlockEntity(BlockPos pos, BlockState state) {
		super(Content.paintedBE.get(), pos, state);
	}

	public PaintedBlockEntity(BlockEntityType<?> tileEntityTypeIn, BlockPos pos, BlockState state) {
		super(tileEntityTypeIn, pos, state);
	}

	public boolean setPaintedBlockState(BlockState blockState) {
		BlockState old = getPaintedBlockState();
		this.blockState = blockState;
		boolean changed = !getPaintedBlockState().equals(old);
		if(changed)markDirtyClient();
		return changed;
	}

	@Override
	public void loadAdditional(ValueInput input) {
		CompoundTag compound = ValueTags.read(input);
		HolderGetter.Provider provider = input.lookup();
		super.loadAdditional(input);
		// Stored with its data version; a state saved by the 1.20.1 builds goes through the data fixers
		blockState = LegacyData.readBlockState(provider.lookupOrThrow(Registries.BLOCK), compound.getCompoundOrEmpty("block"));
		CompoundTag b = compound.getCompoundOrEmpty("block");
		legacyConnections = !b.isEmpty() && !b.contains(LegacyData.DATA_VERSION_KEY);
		markDirtyClient();
	}

	@Override
	public void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		if (blockState != null) {
			output.store("block", CompoundTag.CODEC, LegacyData.writeBlockState(blockState));
		}
	}

	@Override
	public void onLoad() {
		super.onLoad();
		if (legacyConnections && level instanceof ServerLevel sl) {
			legacyConnections = false;
			// A 1.20.1 painted cable (block without connection properties) loads as a framed cable without
			// connections; next tick, outside of chunk loading, they are worked out from the neighbours.
			sl.getServer().schedule(new TickTask(sl.getServer().getTickCount(), () -> {
				if (!isRemoved())FramedInventoryCableBlock.refreshConnections(sl, worldPosition);
			}));
		}
	}

	private void markDirtyClient() {
		setChanged();
		if (getLevel() != null) {
			BlockState state = getLevel().getBlockState(getBlockPos());
			getLevel().sendBlockUpdated(getBlockPos(), state, state, 3);
		}
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider provider) {
		return saveWithFullMetadata(provider);
	}

	public BlockState getPaintedBlockState() {
		return blockState == null ? Blocks.AIR.defaultBlockState() : blockState;
	}

	@Override
	protected void applyImplicitComponents(DataComponentGetter dataComponentInput) {
		super.applyImplicitComponents(dataComponentInput);
		blockState = dataComponentInput.get(Content.paintComponent.get());
	}

	@Override
	protected void collectImplicitComponents(Builder builder) {
		super.collectImplicitComponents(builder);
		if (this.blockState != null) {
			builder.set(Content.paintComponent.get(), blockState);
		}
	}

	@SuppressWarnings("deprecation")
	@Override
	public void removeComponentsFromTag(ValueOutput output) {
		super.removeComponentsFromTag(output);
		output.discard("block");
	}
}
