package com.obscura.storage.neoforge.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import net.minecraft.util.TriState;

import org.jetbrains.annotations.Nullable;

import com.obscura.storage.StorageMod;
import com.obscura.storage.block.entity.PaintedBlockEntity;

/**
 * Renders a painted block with the model of the block it is painted with, or its own model when it is
 * not painted. Details (same intent as the Fabric twin): a failing lookup falls back to the own model instead of rendering
 * nothing, and the render layers are those of the model actually drawn, so quads are emitted once
 * instead of once per layer.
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
			BlockStateModel m = Minecraft.getInstance().getBlockRenderer().getBlockModel(painted);
			// Painted with another painted block: draw our own model, never recurse
			return m == null || m instanceof BakedPaintedModel ? parent : m;
		} catch (Exception e) {
			StorageMod.LOGGER.debug("Failed to get painted block model", e);
			return parent;
		}
	}

	@Override
	public void collectParts(BlockAndTintGetter world, BlockPos pos, BlockState state, RandomSource random, List<BlockModelPart> parts) {
		BlockState painted = paintedState(world, pos);
		BlockStateModel model = modelFor(painted);
		if (model == parent) {
			parent.collectParts(world, pos, state, random, parts);
			return;
		}
		List<BlockModelPart> own = new ArrayList<>();
		model.collectParts(world, pos, painted, random, own);
		own.forEach(part -> parts.add(new PaintedPart(part, painted)));
	}

	@Deprecated
	@Override
	public TextureAtlasSprite particleIcon() {
		return parent.particleIcon();
	}

	@Override
	public TextureAtlasSprite particleIcon(BlockAndTintGetter world, BlockPos pos, BlockState state) {
		BlockState painted = paintedState(world, pos);
		BlockStateModel model = modelFor(painted);
		return model == parent ? parent.particleIcon(world, pos, state) : model.particleIcon(world, pos, painted);
	}

	public Block getBlock() {
		return blockFor;
	}

	/** A part of the painted block's model, drawn in that block's render layer rather than in our block's. */
	private record PaintedPart(BlockModelPart part, BlockState painted) implements BlockModelPart {
		@Override
		public List<BakedQuad> getQuads(@Nullable Direction side) {
			return part.getQuads(side);
		}

		@Deprecated
		@Override
		public boolean useAmbientOcclusion() {
			return part.useAmbientOcclusion();
		}

		@Override
		public TriState ambientOcclusion() {
			return part.ambientOcclusion();
		}

		@Override
		public TextureAtlasSprite particleIcon() {
			return part.particleIcon();
		}

		@Override
		public ChunkSectionLayer getRenderType(BlockState state) {
			return part.getRenderType(painted);
		}
	}
}
