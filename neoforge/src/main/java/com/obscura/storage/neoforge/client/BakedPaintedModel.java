package com.obscura.storage.neoforge.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import net.neoforged.neoforge.client.model.DynamicBlockStateModel;

import com.obscura.storage.StorageMod;
import com.obscura.storage.block.entity.PaintedBlockEntity;

/**
 * Renders a painted block with the model of the block it is painted with, or its own model when it is
 * not painted. Details (same intent as the Fabric twin): a failing lookup falls back to the own model instead of rendering
 * nothing, and every quad carries the render layer and tint index of the model it comes from.
 */
public class BakedPaintedModel implements DynamicBlockStateModel {
	private final Block blockFor;
	private final BlockStateModel parent;

	public BakedPaintedModel(Block blockFor, BlockStateModel parent) {
		this.blockFor = blockFor;
		this.parent = parent;
	}

	/** The painted state of the block entity, or null when the block is not painted. */
	private static BlockState paintedState(BlockAndTintGetter world, BlockPos pos) {
		if (world.getBlockEntity(pos) instanceof PaintedBlockEntity painted) {
			BlockState st = painted.getPaintedBlockState();
			return st == null || st.isAir() ? null : st;
		}
		return null;
	}

	private BlockStateModel modelFor(BlockState painted) {
		if (painted == null)return parent;
		try {
			BlockStateModel m = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(painted);
			// Painted with another painted block: draw our own model, never recurse
			return m == null || m instanceof BakedPaintedModel ? parent : m;
		} catch (Exception e) {
			StorageMod.LOGGER.debug("Failed to get painted block model", e);
			return parent;
		}
	}

	@Override
	public void collectParts(BlockAndTintGetter world, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
		BlockState painted = paintedState(world, pos);
		BlockStateModel model = modelFor(painted);
		if (model == parent)parent.collectParts(world, pos, state, random, parts);
		else model.collectParts(world, pos, painted, random, parts);
	}

	@Deprecated
	@Override
	public Material.Baked particleMaterial() {
		return parent.particleMaterial();
	}

	@Override
	public Material.Baked particleMaterial(BlockAndTintGetter world, BlockPos pos, BlockState state) {
		BlockState painted = paintedState(world, pos);
		BlockStateModel model = modelFor(painted);
		return model == parent ? parent.particleMaterial(world, pos, state) : model.particleMaterial(world, pos, painted);
	}

	@Deprecated
	@Override
	public int materialFlags() {
		return parent.materialFlags();
	}

	/** The layers and animations of the painted look, not of our own model. */
	@Override
	public int materialFlags(BlockAndTintGetter world, BlockPos pos, BlockState state) {
		BlockState painted = paintedState(world, pos);
		BlockStateModel model = modelFor(painted);
		return model == parent ? parent.materialFlags(world, pos, state) : model.materialFlags(world, pos, painted);
	}

	/** The geometry depends on the block entity, so no renderer may cache it. */
	@Override
	public Object createGeometryKey(BlockAndTintGetter world, BlockPos pos, BlockState state, RandomSource random) {
		return null;
	}

	public Block getBlock() {
		return blockFor;
	}


}
