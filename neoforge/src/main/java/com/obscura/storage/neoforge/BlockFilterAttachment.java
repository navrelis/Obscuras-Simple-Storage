package com.obscura.storage.neoforge;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.common.util.ValueIOSerializable;

import com.obscura.storage.inventory.BlockFilter;
import com.obscura.storage.util.ValueTags;

public class BlockFilterAttachment implements ValueIOSerializable {
	private final BlockFilter filter;

	public BlockFilterAttachment(IAttachmentHolder holder) {
		filter = new BlockFilter((BlockEntity) holder);
	}

	@Override
	public void serialize(ValueOutput output) {
		filter.serialize(output);
	}

	@Override
	public void deserialize(ValueInput input) {
		filter.deserializeNBT(input.lookup(), ValueTags.read(input));
	}

	public BlockFilter getFilter() {
		return filter;
	}
}
