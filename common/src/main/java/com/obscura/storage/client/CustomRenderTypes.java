package com.obscura.storage.client;

import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.OutputTarget;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;

import com.obscura.storage.StorageMod;

public abstract class CustomRenderTypes {
	/** Vanilla's line pipeline without the depth test: visible through blocks. */
	private static final RenderPipeline LINES_NO_DEPTH_PIPELINE = RenderPipeline.builder(RenderPipelines.LINES_SNIPPET)
			.withLocation(Identifier.fromNamespaceAndPath(StorageMod.modid, "pipeline/lines_no_depth"))
			.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
			.build();

	private static final RenderType LINES_NO_DEPTH = RenderType.create("simple_storage_remastered:lines_no_depth",
			RenderSetup.builder(LINES_NO_DEPTH_PIPELINE).setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING).setOutputTarget(OutputTarget.ITEM_ENTITY_TARGET).createRenderSetup());

	private CustomRenderTypes() {
	}

	public static RenderType linesNoDepth() {
		return LINES_NO_DEPTH;
	}
}
