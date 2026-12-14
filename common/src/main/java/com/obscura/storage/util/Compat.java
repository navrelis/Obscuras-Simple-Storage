package com.obscura.storage.util;

import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;

import com.mojang.brigadier.context.CommandContext;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.coordinates.Coordinates;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Methods of 1.20.1 that 1.19.2 does not have. */
public final class Compat {
	private Compat() {}

	public static ItemStack copyWithCount(ItemStack stack, int count) {
		ItemStack copy = stack.copy();
		copy.setCount(count);
		return copy;
	}

	/** BlockPosArgument.getBlockPos: unlike getLoadedBlockPos it takes unloaded positions too. */
	public static BlockPos getBlockPos(CommandContext<CommandSourceStack> context, String name) {
		return context.getArgument(name, Coordinates.class).getBlockPos(context.getSource());
	}

	/** Squared distance from a point to the box, 0 inside. */
	public static double distanceToSqr(AABB box, Vec3 p) {
		double x = Math.max(Math.max(box.minX - p.x, p.x - box.maxX), 0);
		double y = Math.max(Math.max(box.minY - p.y, p.y - box.maxY), 0);
		double z = Math.max(Math.max(box.minZ - p.z, p.z - box.maxZ), 0);
		return x * x + y * y + z * z;
	}

	/** The written size of the tag in bytes (for statistics). */
	public static int sizeInBytes(CompoundTag tag) {
		DataOutputStream out = new DataOutputStream(OutputStream.nullOutputStream());
		try {
			NbtIo.write(tag, out);
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
		return out.size();
	}
}
