import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.imageio.ImageIO;

/**
 * Writes the dark mode resource pack from the mod's own GUI textures. Run in the repository root:
 * {@code java tools/DarkGuiTextures.java}
 */
public class DarkGuiTextures {
	private static final String TEXTURES = "assets/simple_storage_remastered/textures/gui";
	private static final Path SOURCE = Path.of("common/src/main/resources", TEXTURES);
	private static final Path TARGET = Path.of("common/src/main/resources/resourcepacks/dark", TEXTURES);

	/** Arrows and symbols painted on a sheet (x, y, width, height), made lighter than the panel. */
	private static final Map<String, int[][]> GLYPHS = Map.of(
			"crafting_terminal", new int[][] {{84, 124, 28, 24}},
			"inventory_configurator", new int[][] {{80, 31, 16, 16}},
			"ejector", new int[][] {{134, 34, 18, 18}},
			"exporter", new int[][] {{128, 34, 28, 18}},
			"extractor", new int[][] {{128, 34, 28, 18}},
			"workshop/anvil", new int[][] {{36, 110, 20, 17}, {50, 132, 20, 20}, {98, 132, 28, 20}},
			"workshop/crafting", new int[][] {{84, 124, 28, 24}},
			"workshop/smithing", new int[][] {{8, 110, 16, 16}, {62, 132, 26, 22}},
			"workshop/grindstone", new int[][] {{90, 120, 28, 26}});

	/** Icons drawn in dark grey, unreadable on a dark button as they are. */
	private static final Set<String> CLASSIC_DARK_ICONS = Set.of("control_ae", "control_def", "control_rs", "counter_reset",
			"disposal_paused", "ejector_mode_continuous", "greater_than", "less_than", "refill_off", "refill_on", "side_down",
			"side_east", "side_north", "side_south", "side_up", "side_west", "skip_inv", "sort_asc", "sort_by_mod", "sort_desc",
			"sort_item_group", "sort_name", "sort_registry_id", "xp_deposit", "xp_withdraw");

	public static void main(String[] args) throws IOException {
		List<Path> files;
		try (var walk = Files.walk(SOURCE)) {
			files = walk.filter(Files::isRegularFile).toList();
		}
		for (Path file : files) {
			String name = SOURCE.relativize(file).toString().replace('\\', '/');
			Path out = TARGET.resolve(name);
			Files.createDirectories(out.getParent());
			// Sprite scaling is read from the pack the sprite comes from, so the .mcmeta files go along
			if (!name.endsWith(".png")) {
				Files.copy(file, out, StandardCopyOption.REPLACE_EXISTING);
				continue;
			}
			BufferedImage img = argb(ImageIO.read(file.toFile()));
			if (name.startsWith("sprites/")) sprite(img, name);
			else sheet(img, name.replace(".png", "").replace("classic/", ""));
			ImageIO.write(img, "png", out.toFile());
		}
		filingCabinet("");
		filingCabinet("classic/");
	}

	private static void sheet(BufferedImage img, String name) {
		int[][] glyphs = GLYPHS.getOrDefault(name, new int[0][]);
		for (int y = 0; y < img.getHeight(); y++) {
			for (int x = 0; x < img.getWidth(); x++) {
				int c = img.getRGB(x, y);
				boolean glyph = false;
				for (int[] r : glyphs) glyph |= x >= r[0] && y >= r[1] && x < r[0] + r[2] && y < r[1] + r[3] && !panel(c)
						// The configurator's symbol sits in a slot, whose grey stays a slot
						&& !(name.equals("inventory_configurator") && c == 0xFF8B8B8B);
				img.setRGB(x, y, glyph ? glyph(c) : darken(c, 1f));
			}
		}
	}

	private static void sprite(BufferedImage img, String name) {
		String icon = name.substring(name.lastIndexOf('/') + 1).replace(".png", "");
		boolean widget = name.contains("widget/");
		boolean clear = name.startsWith("sprites/classic/widget/clear_button");
		boolean lighten = icon.startsWith("upgrade_") || name.startsWith("sprites/classic/") && CLASSIC_DARK_ICONS.contains(icon);
		if (!widget && !lighten) return;
		for (int y = 0; y < img.getHeight(); y++) {
			for (int x = 0; x < img.getWidth(); x++) {
				int c = img.getRGB(x, y);
				// Buttons stay a step lighter than the panel they sit on
				if (!widget) img.setRGB(x, y, lighten(c));
				// The classic clear button's cross is black or dark grey
				else if (clear && c == 0xFF000000) img.setRGB(x, y, 0xFFC0C0C0);
				else if (clear && c == 0xFF626262) img.setRGB(x, y, 0xFF707070);
				else img.setRGB(x, y, darken(c, 1.3f));
			}
		}
	}

	/** The wood and grey of the panels get darker; other colours are accents and only dim a little. */
	private static int darken(int argb, float lift) {
		float[] hsb = hsb(argb);
		int lum = lum(argb);
		if (hsb[1] < 0.18f) return scale(argb, curve(lum) * lift / Math.max(1, lum));
		if (wood(hsb)) return scale(argb, 0.36f * lift);
		return scale(argb, 0.8f);
	}

	/** Grey value of the dark sheet for a grey of the original: outline, slot edge, slot, panel, highlight. */
	private static float curve(int lum) {
		int[] from = {0, 85, 139, 198, 255}, to = {0, 20, 40, 56, 92};
		for (int i = 1; i < from.length; i++) {
			if (lum <= from[i]) return to[i - 1] + (to[i] - to[i - 1]) * (lum - from[i - 1]) / (float) (from[i] - from[i - 1]);
		}
		return to[to.length - 1];
	}

	/** The panel fill of the oak and the classic sheets, which a glyph rectangle leaves alone. */
	private static boolean panel(int argb) {
		return argb >>> 24 == 0 || argb == 0xFFC29D62 || argb == 0xFFB8945F || argb == 0xFFC6C6C6;
	}

	private static int glyph(int argb) {
		float[] hsb = hsb(argb);
		if (hsb[1] < 0.18f) return gray(argb, 135);
		return wood(hsb) ? scale(argb, 1.05f) : argb;
	}

	private static int lighten(int argb) {
		int lum = lum(argb);
		return argb >>> 24 != 0 && hsb(argb)[1] < 0.2f && lum < 130 ? gray(argb, 215 - lum / 2) : argb;
	}

	private static boolean wood(float[] hsb) {
		return hsb[0] > 0.05f && hsb[0] < 0.15f;
	}

	private static float[] hsb(int argb) {
		return Color.RGBtoHSB(argb >> 16 & 255, argb >> 8 & 255, argb & 255, null);
	}

	private static int lum(int argb) {
		return ((argb >> 16 & 255) * 3 + (argb >> 8 & 255) * 6 + (argb & 255)) / 10;
	}

	private static int gray(int argb, int v) {
		return argb & 0xFF000000 | v << 16 | v << 8 | v;
	}

	private static int scale(int argb, float f) {
		int r = Math.min(255, Math.round((argb >> 16 & 255) * f));
		int g = Math.min(255, Math.round((argb >> 8 & 255) * f));
		int b = Math.min(255, Math.round((argb & 255) * f));
		return argb & 0xFF000000 | r << 16 | g << 8 | b;
	}

	/**
	 * The filing cabinet uses the vanilla chest sheet outside dark mode. Its dark sheet has the same layout,
	 * put together from two other dark sheets: top edge, six slot rows, and the player inventory from y 126.
	 */
	private static void filingCabinet(String style) throws IOException {
		BufferedImage filter = ImageIO.read(TARGET.resolve(style + "item_filter.png").toFile());
		BufferedImage top = ImageIO.read(TARGET.resolve(style + "inventory_configurator.png").toFile());
		BufferedImage out = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
		copy(top, out, 0, 17, 0);
		for (int row = 0; row < 6; row++) copy(filter, out, 83, 18, 17 + row * 18);
		copy(filter, out, 70, 1, 125);
		copy(filter, out, 70, 96, 126);
		ImageIO.write(out, "png", TARGET.resolve(style + "filing_cabinet.png").toFile());
	}

	private static void copy(BufferedImage from, BufferedImage to, int fromY, int height, int toY) {
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < 176; x++) to.setRGB(x, toY + y, from.getRGB(x, fromY + y));
		}
	}

	private static BufferedImage argb(BufferedImage src) {
		BufferedImage img = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
		img.getGraphics().drawImage(src, 0, 0, null);
		return img;
	}
}
