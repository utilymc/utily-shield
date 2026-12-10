package dev.utily.shield.sandbox.aot;

import com.dylibso.chicory.compiler.InterpreterFallback;
import com.dylibso.chicory.compiler.internal.ByteClassCollector;
import com.dylibso.chicory.compiler.internal.Compiler;
import com.dylibso.chicory.compiler.internal.CompilerResult;
import com.dylibso.chicory.wasm.Parser;
import com.dylibso.chicory.wasm.WasmModule;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Build step: compiles freetype.wasm to JVM bytecode with Chicory's compiler, so the game runs FreeType as plain Java
 * classes instead of interpreting the module. The classes only need Chicory's runtime, not the compiler or ASM.
 *
 * <p>Arguments: the wasm file, the output folder for the classes, the main class name.</p>
 */
public final class CompileWasm {
	public static void main(String[] args) throws Exception {
		Path wasm = Path.of(args[0]), out = Path.of(args[1]);
		String className = args[2];
		WasmModule module = Parser.parse(wasm);
		CompilerResult result = Compiler.builder(module)
				.withClassName(className)
				.withInterpreterFallback(InterpreterFallback.WARN)
				.withClassCollectorFactory(ByteClassCollector::new)
				.build()
				.compile();
		long bytes = 0;
		for (Map.Entry<String, byte[]> e : result.classBytes().entrySet()) {
			Path file = out.resolve(e.getKey().replace('.', '/') + ".class");
			Files.createDirectories(file.getParent());
			Files.write(file, e.getValue());
			bytes += e.getValue().length;
		}
		System.out.printf("freetype.wasm -> %d classes, %d KiB, %d functions left to the interpreter %s%n",
				result.classBytes().size(), bytes >> 10, result.interpretedFunctions().size(), result.interpretedFunctions());
	}
}
