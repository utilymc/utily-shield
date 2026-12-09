package dev.utily.shield.mixin;

import com.mojang.blaze3d.font.TrueTypeGlyphProvider;
import dev.utily.shield.Shield;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Measuring a glyph of a TrueType font: without hinting (see {@link Shield}). 1.21 and 1.21.1 load the glyph in
 * {@code getGlyph}, 1.21.2 and newer in {@code loadGlyph}; whichever calls FreeType is changed.
 */
@Mixin(TrueTypeGlyphProvider.class)
public abstract class GlyphLoadMixin {
	@ModifyArg(method = {"loadGlyph", "getGlyph"}, index = 2, at = @At(value = "INVOKE", remap = false,
			target = "Lorg/lwjgl/util/freetype/FreeType;FT_Load_Glyph(Lorg/lwjgl/util/freetype/FT_Face;II)I"))
	private int utilyShield$noHinting(int flags) {
		return Shield.glyphFlags(flags);
	}
}
