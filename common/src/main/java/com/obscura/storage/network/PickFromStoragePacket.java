package com.obscura.storage.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** Builder's Reach: the block, the face (3D data value, -1 when not sent) and the hit location relative to the block. */
public record PickFromStoragePacket(BlockPos pos, int face, float dx, float dy, float dz) implements ModPacket {

	/** Face byte plus three floats, what follows the block position. */
	private static final int HIT_BYTES = 1 + 3 * 4;

	public PickFromStoragePacket(FriendlyByteBuf buf) {
		this(buf.readBlockPos(), buf.readableBytes() >= HIT_BYTES, buf);
	}

	// A sender without the hit (an older version) only sends the block
	private PickFromStoragePacket(BlockPos pos, boolean hit, FriendlyByteBuf buf) {
		this(pos, hit ? buf.readByte() : -1, hit ? buf.readFloat() : 0, hit ? buf.readFloat() : 0, hit ? buf.readFloat() : 0);
	}

	@Override
	public void write(FriendlyByteBuf buf) {
		buf.writeBlockPos(pos);
		buf.writeByte(face);
		buf.writeFloat(dx);
		buf.writeFloat(dy);
		buf.writeFloat(dz);
	}

	@Override
	public ResourceLocation channel(boolean toClient) {
		return NetworkHandler.PICK_FROM_STORAGE_C2S;
	}
}
