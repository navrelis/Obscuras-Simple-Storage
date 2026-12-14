package com.obscura.storage.fabric.client;

import java.util.function.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import com.obscura.storage.StorageMod;
import com.obscura.storage.block.entity.PaintedBlockEntity;

public class BakedPaintedModel extends WrapperBlockStateModel {
	private static final ConcurrentHashMap<BlockState, BlockStateModel> MODEL_CACHE = new ConcurrentHashMap<>();

	public BakedPaintedModel(BlockStateModel parent) {
		super(parent);
	}

	public static void clearCache() {
		MODEL_CACHE.clear();
	}

	@Override
	public void emitQuads(QuadEmitter emitter, BlockAndTintGetter blockView, BlockPos pos, BlockState state,
			RandomSource random, Predicate<Direction> cullTest) {
		BlockEntity tile = blockView.getBlockEntity(pos);
		if(tile instanceof PaintedBlockEntity) {
			BlockStateModel model = null;
			try {
				BlockState blockstate = ((PaintedBlockEntity)tile).getPaintedBlockState();
				if (blockstate == null || blockstate == Blocks.AIR.defaultBlockState()) {
					blockstate = state;
					model = wrapped;
				}
				if(model == null) {
					final BlockState lookupState = blockstate;
					model = MODEL_CACHE.computeIfAbsent(lookupState, s -> Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(s));
				}
				if (!(model instanceof BakedPaintedModel)) {
					model.emitQuads(emitter, blockView, pos, state, random, cullTest);
					return;
				}
			} catch (Exception e) {
				StorageMod.LOGGER.debug("Failed to get painted block model", e);
			}
		}

		for(Direction direction : Direction.values()) {
			// Add a new face to the mesh
			emitter.square(direction, 0.0f, 0.0f, 1.0f, 1.0f, 0.0f);
			// Set the sprite of the face, must be called after .square()
			// We haven't specified any UV coordinates, so we want to use the whole texture. BAKE_LOCK_UV does exactly that.
			emitter.materialBake(wrapped.particleMaterial(), MutableQuadView.BAKE_LOCK_UV);
			// Enable texture usage
			emitter.color(0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF);
			// Add the quad to the mesh
			emitter.emit();
		}
	}

	/**
	 * The painted look as plain quads, for renderers without the Fabric Rendering API (Sodium 0.5.x without
	 * Indium never calls {@link #emitQuads}). Returns {@code fallback} when there is nothing to paint.
	 */
	public static List<BakedQuad> paintedQuads(BlockAndTintGetter world, BlockPos pos, Direction face,
			RandomSource random, List<BakedQuad> fallback) {
		try {
			BlockEntity tile = world.getBlockEntity(pos);
			if (tile instanceof PaintedBlockEntity painted) {
				return paintedQuads(painted.getPaintedBlockState(), BakedPaintedModel::cachedModel, face, random, fallback);
			}
		} catch (Exception e) {
			StorageMod.LOGGER.debug("Failed to get painted block quads", e);
		}
		return fallback;
	}

	public static List<BakedQuad> paintedQuads(BlockState paintedState, Function<BlockState, BlockStateModel> modelLookup,
			Direction face, RandomSource random, List<BakedQuad> fallback) {
		if (paintedState == null || paintedState == Blocks.AIR.defaultBlockState()) {
			return fallback;
		}
		try {
			BlockStateModel model = modelLookup.apply(paintedState);
			if (model == null || model instanceof BakedPaintedModel) {
				return fallback;
			}
			List<BlockStateModelPart> parts = new ArrayList<>();
			model.collectParts(random, parts);
			if (parts.size() == 1) {
				return parts.get(0).getQuads(face);
			}
			List<BakedQuad> quads = new ArrayList<>();
			parts.forEach(part -> quads.addAll(part.getQuads(face)));
			return quads;
		} catch (Exception e) {
			StorageMod.LOGGER.debug("Failed to get painted block quads", e);
			return fallback;
		}
	}

	private static BlockStateModel cachedModel(BlockState state) {
		return MODEL_CACHE.computeIfAbsent(state, s -> Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(s));
	}

	/** The layers and animations of the painted look, not of the wrapped model. */
	@Override
	public int materialFlags(BlockAndTintGetter blockView, BlockPos pos, BlockState state, RandomSource random) {
		if (blockView.getBlockEntity(pos) instanceof PaintedBlockEntity painted) {
			BlockState paint = painted.getPaintedBlockState();
			if (paint != null && !paint.isAir()) {
				BlockStateModel model = cachedModel(paint);
				if (!(model instanceof BakedPaintedModel))return model.materialFlags(blockView, pos, paint, random);
			}
		}
		return super.materialFlags(blockView, pos, state, random);
	}

	/** The geometry depends on the block entity, so no renderer may cache it by the wrapped model's key. */
	@Override
	public Object createGeometryKey(BlockAndTintGetter blockView, BlockPos pos, BlockState state, RandomSource random) {
		return null;
	}
}
