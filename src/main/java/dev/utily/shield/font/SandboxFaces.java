package dev.utily.shield.font;

import dev.utily.shield.Shield;
import dev.utily.shield.sandbox.WasmFreeType;
import org.lwjgl.PointerBuffer;
import org.lwjgl.util.freetype.FT_Face;

import java.nio.ByteBuffer;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * TrueType fonts from resource packs in the FreeType sandbox ({@link WasmFreeType}: FreeType 2.15 as WebAssembly,
 * run by Chicory inside the JVM), never in the game's native FreeType.
 *
 * <p>Minecraft loads a TrueType font in {@code TrueTypeGlyphProviderDefinition.load} with {@code FT_New_Memory_Face}
 * and then works with the face it got back. The mixins hand {@code FT_New_Memory_Face} to {@link #open} instead: the
 * font's bytes go into a sandbox of their own and Minecraft gets a {@link SandboxFace}. Every later FreeType call
 * Minecraft makes for a face goes through {@link #get}: a sandboxed face is answered by the sandbox, any other face
 * (one a mod opened itself) goes to native FreeType as before, still without hinting ({@link Shield#glyphFlags}).</p>
 */
public final class SandboxFaces {
	private SandboxFaces() {}

	private static final Map<Long, SandboxFace> FACES = new ConcurrentHashMap<>();
	private static volatile boolean announced;

	/** The sandboxed face behind a face Minecraft holds, or null for a face of native FreeType. */
	public static SandboxFace get(FT_Face face) {
		return face == null ? null : FACES.get(face.address());
	}

	/**
	 * Instead of {@code FT_New_Memory_Face}: opens the font in the sandbox and puts the struct Minecraft will use as its
	 * face into {@code faceOut}. A font the sandbox cannot open throws, and Minecraft leaves it out.
	 */
	public static int open(ByteBuffer data, long index, PointerBuffer faceOut, String font) {
		if (index != 0) throw new IllegalStateException("Utily Shield: font collections are not supported (" + font + ")");
		byte[] bytes = new byte[data.remaining()];
		data.duplicate().get(bytes);
		WasmFreeType.Face face;
		try {
			face = WasmFreeType.open(bytes);
		} catch (WasmFreeType.SandboxException e) {
			throw new IllegalStateException("Utily Shield: the font sandbox could not open " + font + ": " + e.getMessage(), e);
		} catch (LinkageError | RuntimeException e) {
			// the sandbox itself does not work: the font stays out, it never falls back to native FreeType
			throw new IllegalStateException("Utily Shield: the font sandbox is not available, " + font + " is not loaded", e);
		}
		announce(face);
		SandboxFace sandboxed = new SandboxFace(face, font);
		FACES.put(sandboxed.struct, sandboxed);
		faceOut.put(faceOut.position(), sandboxed.struct);
		Shield.LOG.info("Font {} runs in the sandbox ('{}', {})", font, sandboxed.family(), face.format());
		return 0;
	}

	/** Instead of {@code FT_Done_Face} for a sandboxed face. */
	public static int done(SandboxFace face) {
		FACES.remove(face.struct);
		face.done();
		return 0;
	}

	private static void announce(WasmFreeType.Face face) {
		if (announced) return;
		announced = true;
		int v = face.freeTypeVersion();
		Shield.LOG.info("Fonts from resource packs run in FreeType {}.{}.{} inside a WebAssembly sandbox ({}), not in native FreeType",
				v / 10000, v / 100 % 100, v % 100, WasmFreeType.compiled() ? "compiled to bytecode" : "interpreted");
	}
}
