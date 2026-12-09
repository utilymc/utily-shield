package dev.utily.shield;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** 26.2 and newer: the current screen moved to Minecraft.gui. */
final class Screens {
	private Screens() {}

	static Screen current(Minecraft mc) {
		return mc.gui.screen();
	}

	static void open(Minecraft mc, Screen screen) {
		mc.gui.setScreen(screen);
	}
}
