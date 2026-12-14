package dev.utily.shield.sandbox;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Random;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.*;

/** FreeType in WebAssembly without Minecraft: open a real font, render glyphs, survive broken fonts. */
class WasmFreeTypeTest {
	// a TrueType font that every Windows has; the tests that need it are skipped elsewhere
	private static final Path ARIAL = Path.of(System.getenv().getOrDefault("WINDIR", "C:\\Windows"), "Fonts", "arial.ttf");

	private static byte[] arial() throws Exception {
		Assumptions.assumeTrue(Files.isRegularFile(ARIAL), "no " + ARIAL);
		return Files.readAllBytes(ARIAL);
	}

	@Test
	void rendersAHintedGlyph() throws Exception {
		long t0 = System.nanoTime();
		try (var face = WasmFreeType.open(arial())) {
			long t1 = System.nanoTime();
			assertEquals(21500, face.freeTypeVersion());
			assertEquals("TrueType", face.format());
			assertEquals("Arial", face.family());
			face.setPixelSizes(0, 32);
			int glyph = face.charIndex('A');
			assertNotEquals(0, glyph);
			assertEquals(0, face.loadGlyph(glyph, WasmFreeType.LOAD_DEFAULT)); // with hinting: safe in the sandbox
			assertEquals(0, face.render());
			int[] g = face.glyphInfo();
			byte[] bitmap = face.bitmap();
			long t2 = System.nanoTime();
			assertTrue(g[8] > 10 && g[9] > 10, "bitmap " + g[8] + "x" + g[9]);
			assertEquals(g[8] * g[9], bitmap.length);
			assertTrue(count(bitmap) > bitmap.length / 5, "the glyph has ink");
			System.out.printf("open %.1f ms, glyph %.1f ms, 'A' %dx%d advance %d%n", (t1 - t0) / 1e6, (t2 - t1) / 1e6, g[8], g[9], g[0] >> 6);
			print(bitmap, g[8], g[9]);
		}
	}

	@Test
	void listsTheCharacters() throws Exception {
		try (var face = WasmFreeType.open(arial())) {
			int[] n = {0};
			boolean[] seenA = {false};
			face.forEachChar((c, glyph) -> {
				n[0]++;
				if (c == 'A') seenA[0] = true;
				return 0;
			});
			assertTrue(n[0] > 200, "characters: " + n[0]);
			assertTrue(seenA[0]);
		}
	}

	@Test
	void rendersManyGlyphs() throws Exception {
		assertTrue(WasmFreeType.compiled(), "the build compiles freetype.wasm to bytecode");
		byte[] font = arial();
		try {
			double interpreted = msPerGlyph(font, true), compiled = msPerGlyph(font, false);
			System.out.printf("per glyph (load hinted, render, copy; after warm-up): interpreter %.3f ms, compiled %.3f ms, %.1fx%n",
					interpreted, compiled, interpreted / compiled);
			assertTrue(compiled < interpreted, "the compiled module is faster");
		} finally {
			WasmFreeType.useInterpreter(false);
		}
	}

	/** Renders U+0020..U+024F at 24 px a few times and returns the time per glyph of the last round. */
	private static double msPerGlyph(byte[] font, boolean interpreter) throws Exception {
		WasmFreeType.useInterpreter(interpreter);
		assertEquals(!interpreter, WasmFreeType.compiled());
		double ms = 0;
		for (int round = 0; round < (interpreter ? 2 : 4); round++) {
			try (var face = WasmFreeType.open(font)) {
				face.setPixelSizes(0, 24);
				long t0 = System.nanoTime();
				int rendered = 0;
				for (int c = 32; c < 0x250; c++) {
					int glyph = face.charIndex(c);
					if (glyph == 0) continue;
					assertEquals(0, face.loadGlyph(glyph, WasmFreeType.LOAD_DEFAULT));
					assertEquals(0, face.render());
					face.bitmap();
					rendered++;
				}
				assertTrue(rendered > 300);
				ms = (System.nanoTime() - t0) / 1e6 / rendered;
				System.out.printf("%s round %d: %d glyphs, %.3f ms per glyph%n", interpreter ? "interpreter" : "compiled", round, rendered, ms);
			}
		}
		return ms;
	}

	@Test
	void garbageIsAnErrorNotACrash() {
		byte[] junk = new byte[4096];
		new Random(42).nextBytes(junk);
		assertThrows(WasmFreeType.SandboxException.class, () -> WasmFreeType.open(junk));
	}

	@Test
	void brokenFontsStayInTheSandbox() throws Exception {
		byte[] font = arial();
		Random random = new Random(7);
		int opened = 0, refused = 0;
		for (int round = 0; round < 40; round++) {
			// cut the font short or flip bytes in it: FreeType must fail cleanly or trap inside the sandbox
			byte[] bad = round % 2 == 0 ? Arrays.copyOf(font, font.length * (round + 1) / 42) : font.clone();
			if (round % 2 == 1) for (int i = 0; i < 2000; i++) bad[random.nextInt(bad.length)] = (byte) random.nextInt();
			try (var face = WasmFreeType.open(bad)) {
				opened++;
				face.setPixelSizes(0, 32);
				for (int c = 'A'; c <= 'z'; c++) {
					int glyph = face.charIndex(c);
					if (glyph != 0 && face.loadGlyph(glyph, WasmFreeType.LOAD_DEFAULT) == 0) {
						face.render();
						face.bitmap();
					}
				}
			} catch (WasmFreeType.SandboxException e) {
				refused++;
			}
		}
		System.out.printf("broken fonts: %d opened, %d refused or trapped%n", opened, refused);
		assertEquals(40, opened + refused);
	}

	@Test
	void aFontWithoutGlyphsKeepsItsCharmap() throws Exception {
		// a Unicode charmap but no maxp table, so FreeType finds no glyphs: native FreeType selects the charmap and the
		// font loads empty. The sandbox must answer the same, or Minecraft drops the whole font (and the pack) it is in.
		try (var face = WasmFreeType.open(tinyFont(true))) {
			assertEquals(0, face.info()[2], "no glyphs");
			assertEquals(0, face.selectCharmap(WasmFreeType.ENCODING_UNICODE));
			int[] glyph = {-1};
			face.firstChar(glyph);
			assertEquals(0, glyph[0], "no characters");
		}
		// without any charmap FreeType refuses, as natively: invalid charmap handle
		try (var face = WasmFreeType.open(tinyFont(false))) {
			assertEquals(0x26, face.selectCharmap(WasmFreeType.ENCODING_UNICODE));
		}
	}

	/** A TrueType font built here: head, hhea, hmtx, loca, glyf, post, a cmap for U+E000 and U+E001 if asked, no maxp. */
	private static byte[] tinyFont(boolean cmap) {
		var tables = new TreeMap<String, byte[]>();
		ByteBuffer head = ByteBuffer.allocate(54);
		head.putInt(0x00010000).putInt(0x00010000).putInt(0).putInt(0x5F0F3CF5).putShort((short) 0b10).putShort((short) 100);
		tables.put("head", head.array()); // dates, bounds, style and loca format 0 stay zero
		ByteBuffer hhea = ByteBuffer.allocate(36);
		hhea.putInt(0x00010000).putShort((short) 85).putShort((short) -15).position(34);
		hhea.putShort((short) 3);
		tables.put("hhea", hhea.array());
		tables.put("hmtx", ByteBuffer.allocate(12).putShort((short) 10).putShort((short) 0).putShort((short) 10)
				.putShort((short) 0).putShort((short) 10).putShort((short) 0).array());
		tables.put("loca", new byte[8]);
		tables.put("glyf", new byte[4]);
		tables.put("post", ByteBuffer.allocate(32).putInt(0x00030000).array());
		if (cmap) {
			ByteBuffer sub = ByteBuffer.allocate(32); // format 4: U+E000..U+E001 -> glyphs 1..2, then the end segment
			sub.putShort((short) 4).putShort((short) 32).putShort((short) 0).putShort((short) 4).putShort((short) 4)
					.putShort((short) 1).putShort((short) 0);
			sub.putShort((short) 0xE001).putShort((short) 0xFFFF).putShort((short) 0);
			sub.putShort((short) 0xE000).putShort((short) 0xFFFF);
			sub.putShort((short) (1 - 0xE000)).putShort((short) 1);
			sub.putShort((short) 0).putShort((short) 0);
			tables.put("cmap", ByteBuffer.allocate(12 + 32).putShort((short) 0).putShort((short) 1).putShort((short) 3)
					.putShort((short) 1).putInt(12).put(sub.array()).array());
		}
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		ByteBuffer dir = ByteBuffer.allocate(12 + 16 * tables.size());
		dir.putInt(0x00010000).putShort((short) tables.size()).putShort((short) 0).putShort((short) 0).putShort((short) 0);
		int offset = dir.capacity();
		for (var t : tables.entrySet()) {
			dir.put(t.getKey().getBytes(java.nio.charset.StandardCharsets.US_ASCII)).putInt(0).putInt(offset).putInt(t.getValue().length);
			offset += (t.getValue().length + 3) & ~3;
		}
		out.writeBytes(dir.array());
		for (byte[] t : tables.values()) out.writeBytes(Arrays.copyOf(t, (t.length + 3) & ~3));
		return out.toByteArray();
	}

	private static int count(byte[] bitmap) {
		int n = 0;
		for (byte b : bitmap) if ((b & 0xFF) > 64) n++;
		return n;
	}

	private static void print(byte[] bitmap, int width, int rows) {
		String ramp = " .:-=+*#%@";
		for (int y = 0; y < rows; y++) {
			StringBuilder sb = new StringBuilder();
			for (int x = 0; x < width; x++) sb.append(ramp.charAt((bitmap[y * width + x] & 0xFF) * (ramp.length() - 1) / 255));
			System.out.println(sb);
		}
	}
}
