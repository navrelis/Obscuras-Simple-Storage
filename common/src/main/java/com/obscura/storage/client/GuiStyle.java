package com.obscura.storage.client;

import net.minecraft.resources.ResourceLocation;

import com.obscura.storage.Config;
import com.obscura.storage.StorageMod;

/**
 * Picks between the own (oak) GUI art and the classic grey one (the art of v6.0.1 and earlier, in the
 * Tom's Simple Storage look). The classic art sits next to the own art under a {@code classic/} folder,
 * same file names and layout, so only the texture paths change. The option is read once, on first use,
 * so a change needs a game restart.
 */
public final class GuiStyle {
	private static final boolean CLASSIC = Config.classicGui();

	private GuiStyle() {}

	/** Whether the classic grey art is picked, for widgets that are vanilla there. */
	public static boolean classic() {
		return CLASSIC;
	}

	/** A colour for text or a tint drawn by code, which dark mode replaces. */
	public static int color(int normal, int dark) {
		return DarkMode.active() ? dark : normal;
	}

	/** The colour of the labels on a panel. */
	public static int labelColor() {
		return color(0x404040, 0xD8D0C0);
	}

	/** A sprite of the GUI atlas, e.g. {@code icons/tidy} or {@code widget/small_button}. */
	public static ResourceLocation sprite(String path) {
		return ResourceLocation.tryBuild(StorageMod.modid, CLASSIC ? "classic/" + path : path);
	}

	/** A GUI sheet below {@code textures/gui}, e.g. {@code crafting_terminal} or {@code workshop/anvil}. */
	public static ResourceLocation sheet(String name) {
		return ResourceLocation.tryBuild(StorageMod.modid, "textures/gui/" + (CLASSIC ? "classic/" : "") + name + ".png");
	}
}
