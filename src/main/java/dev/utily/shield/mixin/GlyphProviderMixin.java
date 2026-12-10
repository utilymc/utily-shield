package dev.utily.shield.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.font.TrueTypeGlyphProvider;
import dev.utily.shield.Shield;
import dev.utily.shield.font.SandboxFace;
import dev.utily.shield.font.SandboxFaces;
import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FT_Matrix;
import org.lwjgl.util.freetype.FT_Vector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.IntBuffer;

/**
 * Minecraft's TrueType provider: every FreeType call for a sandboxed face goes to the sandbox (see
 * {@link SandboxFaces}); faces of native FreeType keep native FreeType, without hinting.
 *
 * <p>The calls are the same from 1.21 to 26.4, only where they sit moves: 1.21 and 1.21.1 list the characters in
 * {@code getSupportedGlyphs} and load glyphs in {@code getGlyph} (with {@code FT_Get_Char_Index}), 1.21.2 and newer list
 * them in the constructor and load glyphs in {@code loadGlyph}.</p>
 */
@Mixin(TrueTypeGlyphProvider.class)
public abstract class GlyphProviderMixin {
	@Shadow
	private FT_Face face;

	@Inject(method = "<init>", at = @At("RETURN"))
	private void utilyShield$loaded(CallbackInfo ci) {
		SandboxFace sandboxed = SandboxFaces.get(face);
		if (sandboxed != null) sandboxed.loaded();
	}

	@WrapOperation(method = "<init>", at = @At(value = "INVOKE", remap = false,
			target = "Lorg/lwjgl/util/freetype/FreeType;FT_Set_Pixel_Sizes(Lorg/lwjgl/util/freetype/FT_Face;II)I"))
	private int utilyShield$size(FT_Face face, int width, int height, Operation<Integer> original) {
		SandboxFace sandboxed = SandboxFaces.get(face);
		return sandboxed != null ? sandboxed.setPixelSizes(width, height) : original.call(face, width, height);
	}

	@WrapOperation(method = "<init>", at = @At(value = "INVOKE", remap = false,
			target = "Lorg/lwjgl/util/freetype/FreeType;FT_Set_Transform(Lorg/lwjgl/util/freetype/FT_Face;Lorg/lwjgl/util/freetype/FT_Matrix;Lorg/lwjgl/util/freetype/FT_Vector;)V"))
	private void utilyShield$shift(FT_Face face, FT_Matrix matrix, FT_Vector delta, Operation<Void> original) {
		SandboxFace sandboxed = SandboxFaces.get(face);
		if (sandboxed != null) sandboxed.setShift(delta); // Minecraft passes no matrix, only a shift
		else original.call(face, matrix, delta);
	}

	@WrapOperation(method = {"<init>", "getSupportedGlyphs"}, at = @At(value = "INVOKE", remap = false,
			target = "Lorg/lwjgl/util/freetype/FreeType;FT_Get_First_Char(Lorg/lwjgl/util/freetype/FT_Face;Ljava/nio/IntBuffer;)J"))
	private long utilyShield$firstChar(FT_Face face, IntBuffer glyph, Operation<Long> original) {
		SandboxFace sandboxed = SandboxFaces.get(face);
		return sandboxed != null ? sandboxed.firstChar(glyph) : original.call(face, glyph);
	}

	@WrapOperation(method = {"<init>", "getSupportedGlyphs"}, at = @At(value = "INVOKE", remap = false,
			target = "Lorg/lwjgl/util/freetype/FreeType;FT_Get_Next_Char(Lorg/lwjgl/util/freetype/FT_Face;JLjava/nio/IntBuffer;)J"))
	private long utilyShield$nextChar(FT_Face face, long codepoint, IntBuffer glyph, Operation<Long> original) {
		SandboxFace sandboxed = SandboxFaces.get(face);
		return sandboxed != null ? sandboxed.nextChar(codepoint, glyph) : original.call(face, codepoint, glyph);
	}

	// only 1.21 and 1.21.1 look glyphs up by character
	@WrapOperation(method = "getGlyph", require = 0, at = @At(value = "INVOKE", remap = false,
			target = "Lorg/lwjgl/util/freetype/FreeType;FT_Get_Char_Index(Lorg/lwjgl/util/freetype/FT_Face;J)I"))
	private int utilyShield$charIndex(FT_Face face, long codepoint, Operation<Integer> original) {
		SandboxFace sandboxed = SandboxFaces.get(face);
		return sandboxed != null ? sandboxed.charIndex(codepoint) : original.call(face, codepoint);
	}

	@WrapOperation(method = {"getGlyph", "loadGlyph"}, at = @At(value = "INVOKE", remap = false,
			target = "Lorg/lwjgl/util/freetype/FreeType;FT_Load_Glyph(Lorg/lwjgl/util/freetype/FT_Face;II)I"))
	private int utilyShield$loadGlyph(FT_Face face, int index, int flags, Operation<Integer> original) {
		SandboxFace sandboxed = SandboxFaces.get(face);
		return sandboxed != null ? sandboxed.loadGlyph(index, flags, -1, -1) : original.call(face, index, Shield.glyphFlags(flags));
	}

	@WrapOperation(method = "close", at = @At(value = "INVOKE", remap = false,
			target = "Lorg/lwjgl/util/freetype/FreeType;FT_Done_Face(Lorg/lwjgl/util/freetype/FT_Face;)I"))
	private int utilyShield$done(FT_Face face, Operation<Integer> original) {
		SandboxFace sandboxed = SandboxFaces.get(face);
		return sandboxed != null ? SandboxFaces.done(sandboxed) : original.call(face);
	}
}
