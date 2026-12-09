package dev.utily.shield;

import net.minecraft.client.Minecraft;

import java.util.Locale;

/**
 * Shield's few texts in English and German. Without Fabric API, Minecraft does not load language files from mods,
 * and Shield runs without it, so the texts are here.
 */
final class Text {
	private Text() {}

	static String get(String en, String de) {
		try {
			String lang = Minecraft.getInstance().options.languageCode;
			return lang != null && lang.toLowerCase(Locale.ROOT).startsWith("de") ? de : en;
		} catch (Exception e) {
			return en;
		}
	}
}
