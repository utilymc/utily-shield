package dev.utily.shield.font;

import dev.utily.shield.Shield;
import dev.utily.shield.sandbox.WasmFreeType;
import org.lwjgl.util.freetype.FT_Bitmap;
import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FT_GlyphSlot;
import org.lwjgl.util.freetype.FT_Vector;

import java.nio.IntBuffer;

import static org.lwjgl.system.MemoryUtil.*;

/**
 * One font from a resource pack, open in the FreeType sandbox, as Minecraft sees it.
 *
 * <p>Minecraft's font code reads the result of every FreeType call from FreeType's structs ({@code face->glyph},
 * the glyph's advance, its bitmap). So the face Minecraft holds is a struct of our own, in memory we allocate and
 * fill: after each glyph load the sandbox's numbers and coverage bitmap are copied into it. Native FreeType never gets
 * this struct; {@link SandboxFaces} answers every FreeType call for it. Even if a call slipped past, FreeType would find
 * an empty face (no driver, no size, no charmap) and return an error instead of reading the font.</p>
 *
 * <p><b>Failures.</b> While the font loads ({@code TrueTypeGlyphProviderDefinition.load} and the provider's
 * constructor), a sandbox failure throws: Minecraft leaves the font out ("Failed to load builder") and goes on. Once the
 * font is in use, nothing throws: a trap closes the sandbox, missing glyphs stay empty or blank, and the game runs on.</p>
 */
public final class SandboxFace {
	/** FreeType's error codes we hand back (fterrdef.h). */
	static final int ERR_INVALID_ARGUMENT = 0x06, ERR_INVALID_HANDLE = 0x23, ERR_INVALID_CHARMAP = 0x26;

	final String font;
	/** The struct Minecraft holds as its {@code FT_Face}, and the glyph slot it points to. */
	final long struct, slot;
	private WasmFreeType.Face face;
	private long bitmap;
	private boolean loaded, warned;
	private final int[] glyph = new int[1];

	SandboxFace(WasmFreeType.Face face, String font) {
		this.face = face;
		this.font = font;
		struct = nmemCallocChecked(1, FT_Face.SIZEOF);
		slot = nmemCallocChecked(1, FT_GlyphSlot.SIZEOF);
		memPutAddress(struct + FT_Face.GLYPH, slot);
	}

	String family() { return face == null ? "" : face.family(); }

	/** The provider's constructor finished: from now on failures no longer throw. */
	public synchronized void loaded() { loaded = true; }

	public synchronized String format() {
		return alive() ? face.format() : null;
	}

	/**
	 * FT_Select_Charmap for Unicode, answered by FreeType in the sandbox. A font whose charmap leads to no glyph at all
	 * (one without a maxp table, say) still has its charmap: like native FreeType, it loads with no characters. A wrong
	 * error here would make Minecraft drop the whole font it belongs to, {@code minecraft:default} included, and with it
	 * the resource pack.
	 */
	public synchronized int selectUnicode() {
		if (!alive()) return dead("charmap");
		try {
			return face.selectCharmap(WasmFreeType.ENCODING_UNICODE);
		} catch (WasmFreeType.SandboxException e) {
			return failed(e, ERR_INVALID_CHARMAP);
		}
	}

	public synchronized int setPixelSizes(int width, int height) {
		if (!alive()) return dead("size");
		try {
			face.setPixelSizes(width, height);
			return 0;
		} catch (WasmFreeType.SandboxException e) {
			return failed(e, ERR_INVALID_ARGUMENT);
		}
	}

	public synchronized void setShift(FT_Vector delta) {
		if (!alive()) {
			dead("transform");
			return;
		}
		try {
			face.setShift(delta == null ? 0 : (int) delta.x(), delta == null ? 0 : (int) delta.y());
		} catch (WasmFreeType.SandboxException e) {
			failed(e, 0);
		}
	}

	public synchronized long firstChar(IntBuffer glyphOut) {
		long c = 0;
		glyph[0] = 0;
		if (alive()) {
			try {
				c = Integer.toUnsignedLong(face.firstChar(glyph));
			} catch (WasmFreeType.SandboxException e) {
				failed(e, 0);
				glyph[0] = 0;
				c = 0;
			}
		} else {
			dead("characters");
		}
		glyphOut.put(glyphOut.position(), glyph[0]);
		return c;
	}

	public synchronized long nextChar(long codepoint, IntBuffer glyphOut) {
		long c = 0;
		glyph[0] = 0;
		if (alive()) {
			try {
				c = Integer.toUnsignedLong(face.nextChar((int) codepoint, glyph));
			} catch (WasmFreeType.SandboxException e) {
				failed(e, 0);
				glyph[0] = 0;
				c = 0;
			}
		} else {
			dead("characters");
		}
		glyphOut.put(glyphOut.position(), glyph[0]);
		return c;
	}

	public synchronized int charIndex(long codepoint) {
		if (!alive() || codepoint < 0 || codepoint > Integer.MAX_VALUE) return 0;
		try {
			return face.charIndex((int) codepoint);
		} catch (WasmFreeType.SandboxException e) {
			failed(e, 0);
			return 0;
		}
	}

	/**
	 * FT_Load_Glyph in the sandbox, with hinting as Minecraft asked for it. Without {@code FT_LOAD_RENDER} only the
	 * metrics are needed: a failure gives an empty glyph and no error, so Minecraft never throws. With it the coverage
	 * bitmap goes into the slot; a failure, or a bitmap that does not have the size the image expects, returns an error
	 * and Minecraft leaves that glyph blank.
	 *
	 * @param width the image's width for a render, or -1
	 */
	public synchronized int loadGlyph(int index, int flags, int width, int height) {
		boolean render = (flags & WasmFreeType.LOAD_RENDER) != 0;
		clearSlot();
		if (!alive()) return render ? ERR_INVALID_HANDLE : 0;
		try {
			// the metrics come from the outline (Minecraft loads them with FT_LOAD_NO_BITMAP); the bitmap must match
			int error = face.loadGlyph(index, render ? flags | 8 : flags);
			if (error != 0) {
				warn("FreeType error " + error + " for glyph " + index);
				return render ? error : 0;
			}
			int[] g = face.glyphInfo();
			if (render) {
				if (g[8] != width || g[9] != height) {
					warn("glyph " + index + " rendered at " + g[8] + "x" + g[9] + " instead of " + width + "x" + height);
					return ERR_INVALID_ARGUMENT;
				}
				byte[] coverage = face.bitmap();
				if (coverage.length > 0) {
					bitmap = nmemAllocChecked(coverage.length);
					memByteBuffer(bitmap, coverage.length).put(0, coverage);
				}
			}
			fillSlot(g, render);
			return 0;
		} catch (WasmFreeType.SandboxException e) {
			clearSlot();
			return failed(e, render ? ERR_INVALID_HANDLE : 0);
		}
	}

	/** FT_Done_Face: closes the sandbox and frees the struct. */
	synchronized void done() {
		if (face != null) face.close();
		face = null;
		clearSlot();
		nmemFree(slot);
		nmemFree(struct);
	}

	private void fillSlot(int[] g, boolean render) {
		FT_Vector.create(slot + FT_GlyphSlot.ADVANCE).set(g[0], g[1]);
		memPutInt(slot + FT_GlyphSlot.BITMAP_LEFT, g[6]);
		memPutInt(slot + FT_GlyphSlot.BITMAP_TOP, g[7]);
		long b = slot + FT_GlyphSlot.BITMAP;
		memPutInt(b + FT_Bitmap.WIDTH, g[8]);
		memPutInt(b + FT_Bitmap.ROWS, g[9]);
		memPutInt(b + FT_Bitmap.PITCH, g[8]);
		memPutByte(b + FT_Bitmap.PIXEL_MODE, (byte) 2); // FT_PIXEL_MODE_GRAY
		memPutAddress(b + FT_Bitmap.BUFFER, render ? bitmap : NULL);
	}

	/** An empty glyph: no advance, no bitmap. */
	private void clearSlot() {
		memSet(slot, 0, FT_GlyphSlot.SIZEOF);
		if (bitmap != NULL) {
			nmemFree(bitmap);
			bitmap = NULL;
		}
	}

	private boolean alive() {
		return face != null && face.isOpen();
	}

	/** While loading: throw, so Minecraft leaves the font out. Later: log once and hand back {@code error}. */
	private int failed(WasmFreeType.SandboxException e, int error) {
		if (!loaded) {
			throw new IllegalStateException("Utily Shield: the font sandbox stopped " + font + ": " + e.getMessage(), e);
		}
		if (!warned) {
			warned = true;
			if (alive()) Shield.LOG.warn("Font {}: {} (shown blank)", font, e.getMessage());
			else Shield.LOG.warn("The font sandbox stopped {}: {}. Its text stays blank; the game is not affected.", font, e.getMessage());
		}
		return error;
	}

	private int dead(String what) {
		if (!loaded) throw new IllegalStateException("Utily Shield: " + font + " is closed (" + what + ")");
		return ERR_INVALID_HANDLE;
	}

	private void warn(String message) {
		if (warned) return;
		warned = true;
		Shield.LOG.warn("Font {}: {} (shown blank)", font, message);
	}
}
