package dev.utily.shield.mixin;

import dev.utily.shield.ServerPacks;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.IoSupplier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.InputStream;

/**
 * A server pack loaded without fonts and shaders: its {@code font/} and {@code shaders/} files are not there, so the
 * game uses its own (or those of the player's packs). Works on the zip's paths and on the ids of listed files, which
 * keeps it free of the resource id class Minecraft renamed in 1.21.11.
 */
@Mixin(FilePackResources.class)
public abstract class PackFilterMixin {
	/** Every file lookup ({@code assets/<namespace>/<path>}) goes through here. */
	@Inject(method = "getResource(Ljava/lang/String;)Lnet/minecraft/server/packs/resources/IoSupplier;", at = @At("HEAD"), cancellable = true)
	private void utilyShield$hideFile(String file, CallbackInfoReturnable<IoSupplier<InputStream>> cir) {
		if (!file.startsWith("assets/")) return;
		int slash = file.indexOf('/', 7);
		if (slash > 0 && ServerPacks.hidden(packId(), file.substring(slash + 1))) cir.setReturnValue(null);
	}

	@ModifyVariable(method = "listResources", at = @At("HEAD"), argsOnly = true)
	private PackResources.ResourceOutput utilyShield$hideListed(PackResources.ResourceOutput output) {
		String pack = packId();
		if (!ServerPacks.mayHide(pack)) return output;
		return (id, supplier) -> {
			if (!ServerPacks.hidden(pack, id.getPath())) output.accept(id, supplier);
		};
	}

	private String packId() {
		return ((PackResources) (Object) this).location().id();
	}
}
