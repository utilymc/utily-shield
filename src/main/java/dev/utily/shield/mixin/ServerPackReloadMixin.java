package dev.utily.shield.mixin;

import dev.utily.shield.ServerPacks;
import net.minecraft.client.resources.server.DownloadedPackSource;
import net.minecraft.client.resources.server.PackReloadConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Right before Minecraft loads the resource packs a server sent, Utily Shield looks into them and may ask first
 * (see {@link ServerPacks}). Declining reports a failed load to Minecraft, which then loads the packs that were
 * active before, as after any broken pack.
 */
@Mixin(DownloadedPackSource.class)
public abstract class ServerPackReloadMixin {
	@Shadow
	private void startReload(PackReloadConfig.Callbacks callbacks) {
		throw new AssertionError();
	}

	@Inject(method = "startReload", at = @At("HEAD"), cancellable = true)
	private void utilyShield$askFirst(PackReloadConfig.Callbacks callbacks, CallbackInfo ci) {
		boolean held = ServerPacks.hold(callbacks.packsToLoad(),
				() -> startReload(callbacks),
				() -> {
					callbacks.onFailure(false);
					startReload(callbacks);
				});
		if (held) ci.cancel();
	}
}
