package dev.utily.shield;

import org.lwjgl.util.freetype.FreeType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Utily Shield: protects the computer from resource packs that attack the game's native code.
 *
 * <p><b>Fonts (Minecraft2Shell).</b> A TrueType font carries small programs for hinting (the {@code fpgm} and
 * {@code prep} tables and the instructions of every glyph), which FreeType runs in its bytecode interpreter. A crafted
 * font makes FreeType write out of bounds while running them. So TrueType fonts from resource packs never reach the
 * game's native FreeType: they are opened, hinted and rendered by FreeType compiled to WebAssembly, in a sandbox of
 * their own inside the JVM ({@link dev.utily.shield.font.SandboxFaces}). Out-of-bounds writes there stay in the
 * sandbox's memory; text looks exactly as in vanilla, hinting included.</p>
 *
 * <p>Faces that a mod opens in native FreeType itself and hands to Minecraft's font code still load without hinting
 * ({@link #glyphFlags}), the protection of Utily Shield 0.1.0.</p>
 */
public final class Shield {
	private Shield() {}

	public static final Logger LOG = LoggerFactory.getLogger("Utily Shield");

	/**
	 * The load flags for a glyph of native FreeType: hinting and the auto-hinter off, everything else as Minecraft
	 * asked.
	 */
	public static int glyphFlags(int flags) {
		return flags | FreeType.FT_LOAD_NO_HINTING | FreeType.FT_LOAD_NO_AUTOHINT;
	}
}
