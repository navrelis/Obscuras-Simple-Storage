package com.obscura.storage.fabric;

import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import org.ladysnake.cca.api.v3.component.Component;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import com.obscura.storage.inventory.BlockFilter;
import com.obscura.storage.migration.LegacyIds;

public class BlockFilterComponent implements Component {
	/** Where Cardinal Components keeps the block components in a block entity tag. */
	public static final String CCA_KEY = "cardinal_components";

	private BlockFilter filter;
	private BlockEntity be;

	public BlockFilterComponent(BlockEntity be) {
		this.be = be;
	}

	@Override
	public void readData(ValueInput input) {
		input.read("data", CompoundTag.CODEC).ifPresent(data -> {
			filter = new BlockFilter(be);
			filter.deserializeNBT(input.lookup(), data);
		});
	}

	@Override
	public void writeData(ValueOutput output) {
		if(filter != null)
			filter.serialize(output.child("data"));
	}

	public BlockFilter getFilter(boolean make) {
		if (filter == null && make)
			filter = new BlockFilter(be);
		return filter;
	}

	public void remove(Level level, BlockPos pos) {
		if (filter != null) {
			filter.dropContents(level, pos);
			filter.markUnsaved();
		}
		filter = null;
		BlockFilter.bumpConfigEpoch();
	}

	/** Takes an empty entry of this component, and the then empty container, out of a saved block entity tag. */
	public static void removeEmpty(CompoundTag beTag) {
		if (beTag.getCompound(CCA_KEY).isEmpty())return;
		CompoundTag cca = beTag.getCompoundOrEmpty(CCA_KEY);
		String key = LegacyIds.blockFilterKey();
		if (cca.getCompound(key).map(CompoundTag::isEmpty).orElse(false))cca.remove(key);
		if (cca.isEmpty())beTag.remove(CCA_KEY);
	}

	/**
	 * Moves a block filter saved under an old mod id ({@code cardinal_components/obscuras_storage:block_filter},
	 * before v5.0.0 {@code toms_storage:block_filter}) to the current key in a block entity tag that is
	 * about to be loaded, see BlockEntityMixin. An entry under the current key wins, then the newest old
	 * one; the old entries are dropped either way.
	 *
	 * @return whether the tag was changed
	 */
	public static boolean migrateLegacyKey(CompoundTag beTag) {
		if (beTag == null || beTag.getCompound(CCA_KEY).isEmpty())return false;
		CompoundTag cca = beTag.getCompoundOrEmpty(CCA_KEY);
		String current = LegacyIds.blockFilterKey();
		boolean changed = false;
		for (String old : LegacyIds.oldBlockFilterKeys()) {
			if (cca.getCompound(old).isEmpty())continue;
			Tag legacy = cca.get(old);
			cca.remove(old);
			if (cca.getCompound(current).isEmpty())cca.put(current, legacy);
			changed = true;
		}
		return changed;
	}
}
