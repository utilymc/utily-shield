package dev.utily.shield.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.utily.shield.Shield;
import net.minecraft.client.gui.font.providers.TrueTypeGlyphProviderDefinition;
import org.lwjgl.util.freetype.FT_Face;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.io.IOException;

/**
 * Opening a TrueType font from a resource pack: Minecraft asks for the font's format right after FreeType opened it,
 * before any glyph is loaded. That is where Utily Shield checks the font (see {@link Shield#checkFace}).
 */
@Mixin(TrueTypeGlyphProviderDefinition.class)
public abstract class FontFaceMixin {
	@WrapOperation(method = "load", at = @At(value = "INVOKE", remap = false,
			target = "Lorg/lwjgl/util/freetype/FreeType;FT_Get_Font_Format(Lorg/lwjgl/util/freetype/FT_Face;)Ljava/lang/String;"))
	private String utilyShield$check(FT_Face face, Operation<String> original) throws IOException {
		Shield.checkFace(face, this);
		return original.call(face);
	}
}
