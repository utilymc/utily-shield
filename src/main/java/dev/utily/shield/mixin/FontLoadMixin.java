package dev.utily.shield.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.utily.shield.font.SandboxFace;
import dev.utily.shield.font.SandboxFaces;
import net.minecraft.client.gui.font.providers.TrueTypeGlyphProviderDefinition;
import org.lwjgl.PointerBuffer;
import org.lwjgl.util.freetype.FT_Face;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.nio.ByteBuffer;

/**
 * Loading a TrueType font from a resource pack: the font's bytes go to the FreeType sandbox, never to native FreeType
 * (see {@link SandboxFaces}). The same four FreeType calls in {@code load} from 1.21 to 26.4.
 */
@Mixin(TrueTypeGlyphProviderDefinition.class)
public abstract class FontLoadMixin {
	@WrapOperation(method = "load", at = @At(value = "INVOKE", remap = false,
			target = "Lorg/lwjgl/util/freetype/FreeType;FT_New_Memory_Face(JLjava/nio/ByteBuffer;JLorg/lwjgl/PointerBuffer;)I"))
	private int utilyShield$open(long library, ByteBuffer data, long index, PointerBuffer face, Operation<Integer> original) {
		return SandboxFaces.open(data, index, face, utilyShield$name());
	}

	@WrapOperation(method = "load", at = @At(value = "INVOKE", remap = false,
			target = "Lorg/lwjgl/util/freetype/FreeType;FT_Get_Font_Format(Lorg/lwjgl/util/freetype/FT_Face;)Ljava/lang/String;"))
	private String utilyShield$format(FT_Face face, Operation<String> original) {
		SandboxFace sandboxed = SandboxFaces.get(face);
		return sandboxed != null ? sandboxed.format() : original.call(face);
	}

	@WrapOperation(method = "load", at = @At(value = "INVOKE", remap = false,
			target = "Lorg/lwjgl/util/freetype/FreeType;FT_Select_Charmap(Lorg/lwjgl/util/freetype/FT_Face;I)I"))
	private int utilyShield$charmap(FT_Face face, int encoding, Operation<Integer> original) {
		SandboxFace sandboxed = SandboxFaces.get(face);
		return sandboxed != null ? sandboxed.selectUnicode() : original.call(face, encoding);
	}

	@WrapOperation(method = "load", at = @At(value = "INVOKE", remap = false,
			target = "Lorg/lwjgl/util/freetype/FreeType;FT_Done_Face(Lorg/lwjgl/util/freetype/FT_Face;)I"))
	private int utilyShield$done(FT_Face face, Operation<Integer> original) {
		SandboxFace sandboxed = SandboxFaces.get(face);
		return sandboxed != null ? SandboxFaces.done(sandboxed) : original.call(face);
	}

	/** The font's file, like minecraft:custom.ttf (the record's first component, whatever its type is called). */
	private String utilyShield$name() {
		try {
			return String.valueOf(((Record) (Object) this).getClass().getRecordComponents()[0].getAccessor().invoke(this));
		} catch (ReflectiveOperationException | RuntimeException e) {
			return String.valueOf(this);
		}
	}
}
