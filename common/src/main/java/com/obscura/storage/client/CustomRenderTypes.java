package com.obscura.storage.client;

import java.util.Optional;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;

import com.obscura.storage.StorageMod;

public abstract class CustomRenderTypes {
	/** Vanilla's line pipeline without the depth test: visible through blocks. */
	private static final RenderPipeline LINES_NO_DEPTH_PIPELINE = RenderPipeline.builder(RenderPipelines.LINES_SNIPPET)
			.withLocation(Identifier.fromNamespaceAndPath(StorageMod.modid, "pipeline/lines_no_depth"))
			.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
			.withDepthStencilState(Optional.empty())
			.build();

	private static final RenderType LINES_NO_DEPTH = RenderType.create("simple_storage_remastered:lines_no_depth",
			RenderSetup.builder(LINES_NO_DEPTH_PIPELINE).setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING).createRenderSetup());

	private CustomRenderTypes() {
	}

	public static RenderType linesNoDepth() {
		return LINES_NO_DEPTH;
	}
}
