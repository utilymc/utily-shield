package dev.utily.shield;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** 1.21 to 26.1.x: the current screen lives on Minecraft. */
final class Screens {
	private Screens() {}

	static Screen current(Minecraft mc) {
		return mc.screen;
	}

	static void open(Minecraft mc, Screen screen) {
		mc.setScreen(screen);
	}
}
