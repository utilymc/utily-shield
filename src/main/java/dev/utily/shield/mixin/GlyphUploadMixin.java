package dev.utily.shield.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.NativeImage;
import dev.utily.shield.Shield;
import dev.utily.shield.font.SandboxFace;
import dev.utily.shield.font.SandboxFaces;
import org.lwjgl.util.freetype.FT_Face;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Drawing a glyph into the font texture: a sandboxed face renders in the sandbox, at exactly the image's size or not
 * at all (then the glyph stays blank); faces of native FreeType render natively without hinting.
 */
@Mixin(NativeImage.class)
public abstract class GlyphUploadMixin {
	@WrapOperation(method = "copyFromFont", at = @At(value = "INVOKE", remap = false,
			target = "Lorg/lwjgl/util/freetype/FreeType;FT_Load_Glyph(Lorg/lwjgl/util/freetype/FT_Face;II)I"))
	private int utilyShield$render(FT_Face face, int index, int flags, Operation<Integer> original) {
		SandboxFace sandboxed = SandboxFaces.get(face);
		if (sandboxed == null) return original.call(face, index, Shield.glyphFlags(flags));
		NativeImage image = (NativeImage) (Object) this;
		return sandboxed.loadGlyph(index, flags, image.getWidth(), image.getHeight());
	}
}
