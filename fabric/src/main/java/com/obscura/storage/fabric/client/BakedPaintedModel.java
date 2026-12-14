package com.obscura.storage.fabric.client;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Supplier;

import com.mojang.datafixers.util.Pair;

import net.fabricmc.fabric.api.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.FabricBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import com.obscura.storage.StorageMod;
import com.obscura.storage.block.entity.PaintedBlockEntity;

public class BakedPaintedModel implements UnbakedModel, BakedModel, FabricBakedModel {
	private static final Material ID = new Material(TextureAtlas.LOCATION_BLOCKS, new ResourceLocation(StorageMod.modid, "block/trim"));
	private static final ResourceLocation FALLBACK_ID = new ResourceLocation("minecraft:block/stone");
	private static final ConcurrentHashMap<BlockState, BakedModel> MODEL_CACHE = new ConcurrentHashMap<>();
	private TextureAtlasSprite sprite;
	private BakedModel fallback;
	public BakedPaintedModel() {
	}

	public static void clearCache() {
		MODEL_CACHE.clear();
	}

	/**
	 * The quads of the painted block's own model for renderers that never call emitBlockQuads (Sodium
	 * without Indium); {@code fallback} when the block is not painted. Runs on chunk build threads.
	 */
	public static List<BakedQuad> paintedQuads(BlockAndTintGetter world, BlockPos pos, Direction face,
			RandomSource random, List<BakedQuad> fallback) {
		try {
			BlockEntity tile = world.getBlockEntity(pos);
			if(tile instanceof PaintedBlockEntity painted) {
				return paintedQuads(painted.getPaintedBlockState(),
						s -> MODEL_CACHE.computeIfAbsent(s, k -> Minecraft.getInstance().getBlockRenderer().getBlockModel(k)),
						face, random, fallback);
			}
		} catch (Exception e) {
		}
		return fallback;
	}

	public static List<BakedQuad> paintedQuads(BlockState painted, Function<BlockState, BakedModel> modelLookup,
			Direction face, RandomSource random, List<BakedQuad> fallback) {
		if(painted == null || painted == Blocks.AIR.defaultBlockState())
			return fallback;
		try {
			BakedModel model = modelLookup.apply(painted);
			if(model != null && !(model instanceof BakedPaintedModel))
				return model.getQuads(painted, face, random);
		} catch (Exception e) {
		}
		return fallback;
	}

	@Override
	public boolean isVanillaAdapter() {
		return false;
	}

	@Override
	public void emitBlockQuads(BlockAndTintGetter blockView, BlockState state, BlockPos pos,
			Supplier<RandomSource> randomSupplier, RenderContext context) {
		BlockEntity tile = blockView.getBlockEntity(pos);
		if(tile instanceof PaintedBlockEntity) {
			try {
				BlockState st = ((PaintedBlockEntity)tile).getPaintedBlockState();
				if (st == null || st == Blocks.AIR.defaultBlockState()) {
					// Unpainted: fall through to the sprite/trim quad emitter below.
				} else {
					BakedModel model = MODEL_CACHE.computeIfAbsent(st, s -> Minecraft.getInstance().getBlockRenderer().getBlockModel(s));
					if(!(model instanceof BakedPaintedModel)) {
						if(model instanceof FabricBakedModel)
							((FabricBakedModel)model).emitBlockQuads(blockView, st, pos, randomSupplier, context);
						else
							context.bakedModelConsumer().accept(model);
						return;
					}
				}
			} catch (Exception e) {
			}
		}

		QuadEmitter emitter = context.getEmitter();

		for(Direction direction : Direction.values()) {
			// Add a new face to the mesh
			emitter.square(direction, 0.0f, 0.0f, 1.0f, 1.0f, 0.0f);
			// Set the sprite of the face, must be called after .square()
			// We haven't specified any UV coordinates, so we want to use the whole texture. BAKE_LOCK_UV does exactly that.
			emitter.spriteBake(0, sprite, MutableQuadView.BAKE_LOCK_UV);
			// Enable texture usage
			emitter.spriteColor(0, -1, -1, -1, -1);
			// Add the quad to the mesh
			emitter.emit();
		}
	}

	@Override
	public void emitItemQuads(ItemStack stack, Supplier<RandomSource> randomSupplier, RenderContext context) {
		if (fallback instanceof FabricBakedModel)
			((FabricBakedModel) fallback).emitItemQuads(stack, randomSupplier, context);
	}

	@Override
	public ItemOverrides getOverrides() {
		return fallback == null ? ItemOverrides.EMPTY : fallback.getOverrides();
	}

	@Override
	public List<BakedQuad> getQuads(BlockState arg0, Direction arg1, RandomSource arg2) {
		return fallback.getQuads(arg0, arg1, arg2);
	}

	@Override
	public TextureAtlasSprite getParticleIcon() {
		return sprite;
	}

	@Override
	public ItemTransforms getTransforms() {
		return fallback == null ? ItemTransforms.NO_TRANSFORMS : fallback.getTransforms();
	}

	@Override
	public boolean isGui3d() {
		return false;
	}

	@Override
	public boolean isCustomRenderer() {
		return false;
	}

	@Override
	public boolean usesBlockLight() {
		return false;
	}

	@Override
	public boolean useAmbientOcclusion() {
		return true;
	}

	@Override
	public Collection<ResourceLocation> getDependencies() {
		return Collections.emptyList();
	}

	@Override
	public BakedModel bake(ModelBakery loader, Function<Material, TextureAtlasSprite> textureGetter,
			ModelState modelState, ResourceLocation resourceLocation) {
		clearCache();
		sprite = textureGetter.apply(ID);
		fallback = loader.bake(FALLBACK_ID, modelState);
		return this;
	}

	@Override
	public Collection<Material> getMaterials(Function<ResourceLocation, UnbakedModel> function, Set<Pair<String, String>> missing) {
		return Collections.singletonList(ID);
	}
}
