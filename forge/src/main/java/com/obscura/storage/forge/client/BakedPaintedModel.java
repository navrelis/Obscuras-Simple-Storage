package com.obscura.storage.forge.client;

import java.util.List;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import java.util.Collection;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;

import com.obscura.storage.StorageMod;
import com.obscura.storage.block.entity.PaintedBlockEntity;

/**
 * Renders a painted block with the model of the block it is painted with, or its own model when it is
 * not painted. Details (same intent as the Fabric twin): a failing lookup falls back to the own model
 * instead of rendering nothing, and the render layers are those of the model actually drawn, so parts are
 * emitted once instead of once per layer.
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
			BlockStateModel m = Minecraft.getInstance().getBlockRenderer().getBlockModel(painted);
			// Painted with another painted block: draw our own model, never recurse
			return m == null || m instanceof BakedPaintedModel ? parent : m;
		} catch (Exception e) {
			StorageMod.LOGGER.debug("Failed to get painted block model", e);
			return parent;
		}
	}

	@Override
	public void collectParts(RandomSource random, List<BlockModelPart> parts) {
		parent.collectParts(random, parts);
	}

	@Override
	public void collectParts(RandomSource random, List<BlockModelPart> parts, @NotNull ModelData data, @Nullable ChunkSectionLayer layer) {
		modelFor(paintedState(data)).collectParts(random, parts, ModelData.EMPTY, layer);
	}

	@Override
	public TextureAtlasSprite particleIcon() {
		return parent.particleIcon();
	}

	@Override
	public TextureAtlasSprite particleIcon(@NotNull ModelData data) {
		return modelFor(paintedState(data)).particleIcon(ModelData.EMPTY);
	}

	@Override
	public @NotNull ModelData getModelData(@NotNull BlockAndTintGetter world, @NotNull BlockPos pos, @NotNull BlockState state,
			@NotNull ModelData tileData) {
		if (world.getBlockEntity(pos) instanceof PaintedBlockEntity painted)
			return tileData.derive().with(PAINTED_STATE, painted.getPaintedBlockState()).build();
		return tileData;
	}

	@Override
	public Collection<ChunkSectionLayer> getRenderTypes(@NotNull BlockState state, @NotNull RandomSource rand,
			@NotNull ModelData data) {
		BlockState painted = paintedState(data);
		BlockStateModel model = modelFor(painted);
		if (model == parent)return parent.getRenderTypes(state, rand, ModelData.EMPTY);
		return model.getRenderTypes(painted, rand, ModelData.EMPTY);
	}

	public Block getBlock() {
		return blockFor;
	}
}
