package dev.utily.shield.sandbox;

import com.dylibso.chicory.runtime.ExportFunction;
import com.dylibso.chicory.runtime.ImportValues;
import com.dylibso.chicory.runtime.Instance;
import com.dylibso.chicory.runtime.Machine;
import com.dylibso.chicory.runtime.Memory;
import com.dylibso.chicory.wasi.WasiOptions;
import com.dylibso.chicory.wasi.WasiPreview1;
import com.dylibso.chicory.wasm.ChicoryException;
import com.dylibso.chicory.wasm.Parser;
import com.dylibso.chicory.wasm.WasmModule;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.IntBinaryOperator;

/**
 * FreeType in WebAssembly: fonts from resource packs are opened, hinted and rendered here instead of in the game's
 * native FreeType.
 *
 * <p>{@code freetype.wasm} is FreeType 2.15 compiled to WebAssembly (see {@code native/freetype-wasm}); Chicory runs it
 * inside the JVM. Every font gets an instance of its own, with its own linear memory: a crafted font that makes FreeType
 * read or write out of bounds can at worst spoil that memory or make the instance trap. It never reaches the game, the
 * JVM or the computer, and other fonts are not touched. A trap shows up as a {@link SandboxException}; the font is
 * closed and must not be used again.</p>
 *
 * <p>The build compiles the module to JVM bytecode with Chicory's compiler ({@code FreeTypeMachine}, see
 * {@code sandbox/build.gradle}), which runs about six times faster than Chicory's interpreter (0.6 instead of 3.4 ms
 * for a hinted 24 px glyph). The compiled code keeps every guarantee of the sandbox: memory accesses are still checked
 * against the instance's own memory. If the compiled classes cannot be used, the interpreter takes over.</p>
 */
public final class WasmFreeType {
	private WasmFreeType() {}

	private static final String MODULE = "/dev/utily/shield/sandbox/freetype.wasm";
	private static final String MACHINE = "dev.utily.shield.sandbox.FreeTypeMachine";
	private static volatile WasmModule module;
	private static volatile Optional<Function<Instance, Machine>> machine; // empty: the interpreter

	/** FreeType's load flags that Minecraft uses (from freetype.h). */
	public static final int LOAD_DEFAULT = 0, LOAD_NO_HINTING = 1 << 1, LOAD_RENDER = 1 << 2, LOAD_NO_AUTOHINT = 1 << 15;
	/** FreeType's tag for Unicode charmaps ('unic'), for {@link Face#selectCharmap}. */
	public static final int ENCODING_UNICODE = 0x756E6963;

	/** The module, parsed once. */
	static WasmModule module() {
		WasmModule m = module;
		if (m == null) {
			synchronized (WasmFreeType.class) {
				m = module;
				if (m == null) {
					try (InputStream in = WasmFreeType.class.getResourceAsStream(MODULE)) {
						if (in == null) throw new IOException("missing " + MODULE);
						module = m = Parser.parse(in);
					} catch (IOException e) {
						throw new UncheckedIOException(e);
					}
				}
			}
		}
		return m;
	}

	/**
	 * How the module runs: FreeType compiled to JVM bytecode at build time, or {@code null} for Chicory's interpreter when
	 * those classes are missing or do not load.
	 */
	static Function<Instance, Machine> machine() {
		Optional<Function<Instance, Machine>> m = machine;
		if (m == null) {
			synchronized (WasmFreeType.class) {
				m = machine;
				if (m == null) machine = m = Optional.ofNullable(loadCompiled());
			}
		}
		return m.orElse(null);
	}

	private static Function<Instance, Machine> loadCompiled() {
		try {
			MethodHandle ctor = MethodHandles.publicLookup().findConstructor(Class.forName(MACHINE),
					MethodType.methodType(void.class, Instance.class));
			return instance -> {
				try {
					return (Machine) ctor.invoke(instance);
				} catch (RuntimeException | Error e) {
					throw e;
				} catch (Throwable e) {
					throw new IllegalStateException(e);
				}
			};
		} catch (ReflectiveOperationException | LinkageError e) {
			return null;
		}
	}

	/** Whether fonts run as compiled bytecode (true) or in Chicory's interpreter (false). */
	public static boolean compiled() {
		return machine() != null;
	}

	/** Uses Chicory's interpreter from now on, or goes back to the compiled classes (tests, and the fallback). */
	static void useInterpreter(boolean on) {
		machine = on ? Optional.empty() : null;
	}

	/**
	 * Opens a font from its bytes in a sandbox of its own.
	 *
	 * @throws SandboxException when FreeType cannot open it or traps while trying
	 */
	public static Face open(byte[] data) throws SandboxException {
		return new Face(data);
	}

	/** Thrown when FreeType reports an error or the sandbox trapped. */
	public static final class SandboxException extends IOException {
		SandboxException(String message) { super(message); }
		SandboxException(String message, Throwable cause) { super(message, cause); }
	}

	/** One font in its own WebAssembly instance. Not thread-safe; Minecraft uses a font from the render thread. */
	public static final class Face implements AutoCloseable {
		private final WasiPreview1 wasi;
		private final Instance instance;
		private final Memory memory;
		private final ExportFunction free, close, setPixelSizes, setShift, faceInfo, selectCharmap, charIndex, firstChar,
				nextChar, loadGlyph, render, glyphInfo, bitmapPitch, bitmap;
		private final int scratch, data, face;
		private final String family, format;
		private final int version;
		private boolean closed;

		private Face(byte[] bytes) throws SandboxException {
			// no files, no environment, no clock beyond what WASI always has: the module only gets memory
			wasi = WasiPreview1.builder().withOptions(WasiOptions.builder().build()).build();
			try {
				instance = instantiate(wasi);
				memory = instance.memory();
				ExportFunction alloc = instance.export("sf_alloc");
				free = instance.export("sf_free");
				close = instance.export("sf_close");
				setPixelSizes = instance.export("sf_set_pixel_sizes");
				setShift = instance.export("sf_set_shift");
				faceInfo = instance.export("sf_face_info");
				selectCharmap = instance.export("sf_select_charmap");
				charIndex = instance.export("sf_char_index");
				firstChar = instance.export("sf_first_char");
				nextChar = instance.export("sf_next_char");
				loadGlyph = instance.export("sf_load_glyph");
				render = instance.export("sf_render");
				glyphInfo = instance.export("sf_glyph_info");
				bitmapPitch = instance.export("sf_bitmap_pitch");
				bitmap = instance.export("sf_bitmap");

				check(call(instance.export("sf_init")), "FT_Init_FreeType");
				version = call(instance.export("sf_version"));
				scratch = call(alloc, 64);
				data = call(alloc, bytes.length);
				if (scratch == 0 || data == 0) throw new SandboxException("out of sandbox memory");
				memory.write(data, bytes);
				face = call(instance.export("sf_open"), data, bytes.length, 0, scratch);
				if (face == 0) throw new SandboxException("FreeType cannot open this font (error " + memory.readInt(scratch) + ")");
				int familyPtr = call(instance.export("sf_family"), face);
				int formatPtr = call(instance.export("sf_format"), face);
				family = familyPtr == 0 ? "" : memory.readCString(familyPtr);
				format = formatPtr == 0 ? "" : memory.readCString(formatPtr);
			} catch (ChicoryException e) {
				wasi.close();
				throw new SandboxException("the font sandbox trapped while opening the font", e);
			} catch (SandboxException | RuntimeException e) {
				wasi.close();
				throw e;
			}
		}

		private static Instance instantiate(WasiPreview1 wasi) {
			Function<Instance, Machine> machine = machine();
			try {
				return build(wasi, machine);
			} catch (LinkageError e) {
				// the compiled classes load lazily; if the JVM refuses them, the interpreter runs the same module
				if (machine == null) throw e;
				useInterpreter(true);
				return build(wasi, null);
			}
		}

		private static Instance build(WasiPreview1 wasi, Function<Instance, Machine> machine) {
			Instance.Builder builder = Instance.builder(module())
					.withImportValues(ImportValues.builder().addFunction(wasi.toHostFunctions()).build())
					.withInitialize(true);
			if (machine != null) builder.withMachineFactory(machine);
			return builder.build();
		}

		/** FreeType's version in the sandbox, major * 10000 + minor * 100 + patch. */
		public int freeTypeVersion() { return version; }

		public String family() { return family; }

		/** "TrueType", "CFF", … */
		public String format() { return format; }

		public void setPixelSizes(int width, int height) throws SandboxException {
			check(run(() -> call(setPixelSizes, face, width, height)), "FT_Set_Pixel_Sizes");
		}

		/** Shifts every glyph by x and y in 26.6 fixed point (FT_Set_Transform without a matrix). */
		public void setShift(int x, int y) throws SandboxException {
			run(() -> call(setShift, face, x, y));
		}

		/**
		 * The face in numbers: face flags, style flags, number of glyphs, units per em, ascender, descender, height, max
		 * advance width, and of the current size x ppem, y ppem, ascender (26.6), descender (26.6).
		 */
		public int[] info() throws SandboxException {
			run(() -> call(faceInfo, face, scratch));
			return ints(12);
		}

		/** FT_Select_Charmap, e.g. with {@link WasmFreeType#ENCODING_UNICODE}: 0 or FreeType's error. */
		public int selectCharmap(int encoding) throws SandboxException {
			return run(() -> call(selectCharmap, face, encoding));
		}

		public int charIndex(int codepoint) throws SandboxException {
			return run(() -> call(charIndex, face, codepoint));
		}

		/** Calls {@code action(codepoint, glyph)} for every character of the font's charmap, in order. */
		public void forEachChar(IntBinaryOperator action) throws SandboxException {
			int[] glyph = new int[1];
			int c = firstChar(glyph);
			int guard = 0x110000;
			while (glyph[0] != 0 && guard-- > 0) {
				action.applyAsInt(c, glyph[0]);
				c = nextChar(c, glyph);
			}
		}

		/** The first character of the charmap like FT_Get_First_Char; its glyph goes to {@code glyph[0]} (0: none). */
		public int firstChar(int[] glyph) throws SandboxException {
			int c = run(() -> call(firstChar, face, scratch));
			glyph[0] = memory.readInt(scratch);
			return c;
		}

		/** The character after {@code codepoint} like FT_Get_Next_Char; its glyph goes to {@code glyph[0]} (0: none). */
		public int nextChar(int codepoint, int[] glyph) throws SandboxException {
			int c = run(() -> call(nextChar, face, codepoint, scratch));
			glyph[0] = memory.readInt(scratch);
			return c;
		}

		/** Loads a glyph; 0 or FreeType's error. */
		public int loadGlyph(int glyph, int flags) throws SandboxException {
			return run(() -> call(loadGlyph, face, glyph, flags));
		}

		/** Renders the loaded glyph as 8-bit coverage; 0 or FreeType's error. */
		public int render() throws SandboxException {
			return run(() -> call(render, face));
		}

		/**
		 * The loaded glyph: advance x and y (26.6), metrics width, height, bearing x and y (26.6), bitmap left, top,
		 * width, rows.
		 */
		public int[] glyphInfo() throws SandboxException {
			run(() -> call(glyphInfo, face, scratch));
			return ints(10);
		}

		/** The rendered bitmap, width * rows bytes of coverage, row by row from the top. */
		public byte[] bitmap() throws SandboxException {
			int[] g = glyphInfo();
			int width = g[8], rows = g[9];
			if (width <= 0 || rows <= 0) return new byte[0];
			if ((long) width * rows > 16L << 20) throw new SandboxException("glyph bitmap too large: " + width + "x" + rows);
			int pitch = run(() -> call(bitmapPitch, face));
			// 8-bit coverage has at least one byte per pixel; anything narrower is a 1-bit or packed bitmap
			if (Math.abs(pitch) < width) throw new SandboxException("the glyph bitmap is not 8-bit coverage");
			int start = run(() -> call(bitmap, face));
			if (start == 0) return new byte[0];
			byte[] out = new byte[width * rows];
			for (int y = 0; y < rows; y++) {
				// a negative pitch means the rows go from the bottom up
				int row = pitch >= 0 ? start + y * pitch : start + (rows - 1 - y) * -pitch;
				System.arraycopy(memory.readBytes(row, width), 0, out, y * width, width);
			}
			return out;
		}

		/** False once the font was closed or the sandbox trapped. */
		public boolean isOpen() { return !closed; }

		@Override
		public void close() {
			if (closed) return;
			closed = true;
			try {
				call(close, face);
				call(free, data);
				call(free, scratch);
			} catch (RuntimeException ignored) {
				// a trapped instance is simply dropped
			} finally {
				wasi.close();
			}
		}

		private int[] ints(int n) {
			int[] out = new int[n];
			for (int i = 0; i < n; i++) out[i] = memory.readInt(scratch + 4 * i);
			return out;
		}

		private interface Call { int run(); }

		private int run(Call c) throws SandboxException {
			if (closed) throw new SandboxException("the font is closed");
			try {
				return c.run();
			} catch (ChicoryException e) {
				close();
				throw new SandboxException("the font sandbox trapped", e);
			} catch (RuntimeException e) {
				close();
				throw new SandboxException("the font sandbox failed", e);
			}
		}

		private static void check(int error, String what) throws SandboxException {
			if (error != 0) throw new SandboxException(what + " failed with FreeType error " + error);
		}

		private static int call(ExportFunction f, int... args) {
			long[] a = new long[args.length];
			for (int i = 0; i < args.length; i++) a[i] = args[i];
			long[] r = f.apply(a);
			return r == null || r.length == 0 ? 0 : (int) r[0];
		}
	}
}
