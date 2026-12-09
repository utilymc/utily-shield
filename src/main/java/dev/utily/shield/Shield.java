package dev.utily.shield;

import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FreeType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.IntBuffer;

/**
 * Utily Shield: protects the computer from resource packs that attack the game's native code.
 *
 * <p><b>Fonts (Minecraft2Shell).</b> A TrueType font carries small programs for hinting (the {@code fpgm} and
 * {@code prep} tables and the instructions of every glyph), which FreeType runs in its bytecode interpreter. A crafted
 * font makes FreeType write out of bounds while running them. FreeType only runs these programs for hinted glyph
 * loads, so every glyph is loaded with {@code FT_LOAD_NO_HINTING}. {@code FT_LOAD_NO_AUTOHINT} goes with it: for a
 * "tricky" font FreeType drops {@code NO_HINTING} unless {@code NO_AUTOHINT} is set too, and a font counts as tricky by
 * its family name alone, so an attacker could name it after one. Such fonts are not loaded at all. Text in fonts
 * from resource packs looks a little softer without hinting; Minecraft's own fonts are bitmaps and stay the same.</p>
 */
public final class Shield {
	private Shield() {}

	public static final Logger LOG = LoggerFactory.getLogger("Utily Shield");

	private static volatile boolean announced;

	/** The load flags for a glyph: hinting and the auto-hinter off, everything else as Minecraft asked. */
	public static int glyphFlags(int flags) {
		return flags | FreeType.FT_LOAD_NO_HINTING | FreeType.FT_LOAD_NO_AUTOHINT;
	}

	/**
	 * Checked once per font right after FreeType opened it, before any glyph is loaded. Throws for fonts FreeType
	 * would hint anyway; Minecraft then closes the face and leaves the font out ("Failed to load builder").
	 */
	public static void checkFace(FT_Face face, Object font) throws IOException {
		announce(face);
		if ((face.face_flags() & FreeType.FT_FACE_FLAG_TRICKY) != 0) {
			LOG.warn("Blocked a font that FreeType would hint in any case ('{}'): {}", face.family_nameString(), font);
			throw new IOException("Utily Shield blocked this font: FreeType would run its hinting programs in any case");
		}
	}

	/** Logs once which FreeType the game uses and that fonts load without hinting. */
	private static void announce(FT_Face face) {
		if (announced) return;
		announced = true;
		String version = "unknown";
		try (MemoryStack stack = MemoryStack.stackPush()) {
			IntBuffer major = stack.mallocInt(1), minor = stack.mallocInt(1), patch = stack.mallocInt(1);
			FreeType.FT_Library_Version(face.glyph().library(), major, minor, patch);
			version = major.get(0) + "." + minor.get(0) + "." + patch.get(0);
		} catch (Throwable ignored) {
			// only for the log
		}
		LOG.info("FreeType {}: fonts from resource packs load without hinting", version);
	}
}
