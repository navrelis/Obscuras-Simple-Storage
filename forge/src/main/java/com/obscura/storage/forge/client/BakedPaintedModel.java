package com.obscura.storage.forge.client;

import java.util.List;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;

import com.obscura.storage.StorageMod;
import com.obscura.storage.block.entity.PaintedBlockEntity;

/**
 * Renders a painted block with the model of the block it is painted with, or its own model when it is
 * not painted. Details (same intent as the Fabric twin): a failing lookup falls back to the own model
 * instead of rendering nothing. The render layers come with the quads of the model actually drawn.
 */
public class BakedPaintedModel implements BlockStateModel {
	private static final ModelProperty<BlockState> PAINTED_STATE = new ModelProperty<>();

	private final Block blockFor;
	private final BlockStateModel parent;

	public BakedPaintedModel(Block blockFor, BlockStateModel parent) {
		this.blockFor = blockFor;
		this.parent = parent;
	}

	/** The painted state from the model data, or null when the block is not painted. */
	private static BlockState paintedState(ModelData data) {
		BlockState st = data.get(PAINTED_STATE);
		return st == null || st.isAir() ? null : st;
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
	public void collectParts(RandomSource random, List<BlockStateModelPart> parts) {
		parent.collectParts(random, parts);
	}

	@Override
	public void collectParts(RandomSource random, List<BlockStateModelPart> parts, @NotNull ModelData data) {
		modelFor(paintedState(data)).collectParts(random, parts, ModelData.EMPTY);
	}

	@Override
	public Material.Baked particleMaterial() {
		return parent.particleMaterial();
	}

	@Override
	public Material.Baked particleMaterial(@NotNull ModelData data) {
		return modelFor(paintedState(data)).particleMaterial(ModelData.EMPTY);
	}

	@Override
	public @BakedQuad.MaterialFlags int materialFlags() {
		return parent.materialFlags();
	}

	@Override
	public @NotNull ModelData getModelData(@NotNull BlockAndTintGetter world, @NotNull BlockPos pos, @NotNull BlockState state,
			@NotNull ModelData tileData) {
		if (world.getBlockEntity(pos) instanceof PaintedBlockEntity painted)
			return tileData.derive().with(PAINTED_STATE, painted.getPaintedBlockState()).build();
		return tileData;
	}

	public Block getBlock() {
		return blockFor;
	}
}
