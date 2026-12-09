package dev.utily.shield.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import dev.utily.shield.Shield;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Drawing a glyph of a TrueType font into the font texture: without hinting (see {@link Shield}). */
@Mixin(NativeImage.class)
public abstract class GlyphUploadMixin {
	@ModifyArg(method = "copyFromFont", index = 2, at = @At(value = "INVOKE", remap = false,
			target = "Lorg/lwjgl/util/freetype/FreeType;FT_Load_Glyph(Lorg/lwjgl/util/freetype/FT_Face;II)I"))
	private int utilyShield$noHinting(int flags) {
		return Shield.glyphFlags(flags);
	}
}
