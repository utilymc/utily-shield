package dev.utily.shield;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Asks what to do with a server resource pack that brings fonts or shaders: load it without them (the safe choice,
 * first), load everything, or decline the pack. Built only from Minecraft's own widgets, so it looks like the game
 * and works the same in every version.
 */
final class PackPromptScreen extends Screen {
	interface Answer {
		void chosen(ServerPacks.Choice choice, boolean remember);
	}

	private static final int BUTTON_W = 260, BUTTON_H = 20, GAP = 4;

	private final String server;
	private final List<String> fonts;
	private final int shaders;
	private final Answer answer;
	private boolean remember;
	private boolean answered;
	private Checkbox rememberBox;

	PackPromptScreen(String server, List<String> fonts, int shaders, Answer answer) {
		super(Component.literal(Text.get("Utily Shield: resource pack from the server", "Utily Shield: Ressourcenpaket vom Server")));
		this.server = server;
		this.fonts = fonts;
		this.shaders = shaders;
		this.answer = answer;
	}

	@Override
	protected void init() {
		if (rememberBox != null) remember = rememberBox.selected();
		int cx = width / 2;
		int y = Math.max(16, height / 2 - 110);

		StringWidget title = new StringWidget(getTitle(), font);
		title.setX(cx - title.getWidth() / 2);
		title.setY(y);
		addRenderableWidget(title);
		y += 9 + 10;

		MultiLineTextWidget message = new MultiLineTextWidget(Component.literal(message()), font).setMaxWidth(Math.min(320, width - 40)).setCentered(true);
		message.setX(cx - message.getWidth() / 2);
		message.setY(y);
		addRenderableWidget(message);
		y += message.getHeight() + 12;

		rememberBox = Checkbox.builder(Component.literal(Text.get("Remember for this server", "Für diesen Server merken")), font)
				.pos(cx - BUTTON_W / 2, y).selected(remember).build();
		addRenderableWidget(rememberBox);
		y += BUTTON_H + 8;

		addRenderableWidget(Button.builder(Component.literal(Text.get("Load without fonts and shaders", "Ohne Schriften und Shader laden")),
				b -> choose(ServerPacks.Choice.STRIP)).bounds(cx - BUTTON_W / 2, y, BUTTON_W, BUTTON_H).build());
		y += BUTTON_H + GAP;
		addRenderableWidget(Button.builder(Component.literal(Text.get("Load everything (I trust this server)", "Alles laden (ich vertraue dem Server)")),
				b -> choose(ServerPacks.Choice.ALLOW)).bounds(cx - BUTTON_W / 2, y, BUTTON_W, BUTTON_H).build());
		y += BUTTON_H + GAP;
		addRenderableWidget(Button.builder(Component.literal(Text.get("Decline the pack", "Paket ablehnen")),
				b -> choose(ServerPacks.Choice.DECLINE)).bounds(cx - BUTTON_W / 2, y, BUTTON_W, BUTTON_H).build());
	}

	private String message() {
		StringBuilder s = new StringBuilder(Text.get(server + " sends a resource pack with ", server + " schickt ein Ressourcenpaket mit "));
		String f = fonts.size() == 1 ? Text.get("1 font", "1 Schrift") : Text.get(fonts.size() + " fonts", fonts.size() + " Schriften");
		String sh = shaders == 1 ? Text.get("1 shader file", "1 Shader-Datei") : Text.get(shaders + " shader files", shaders + " Shader-Dateien");
		if (!fonts.isEmpty() && shaders > 0) s.append(f).append(Text.get(" and ", " und ")).append(sh);
		else s.append(fonts.isEmpty() ? sh : f);
		s.append(".\n\n").append(Text.get(
				"Fonts and shaders are read by the game's native code, where an attack can reach your computer. Load them only if you trust this server.",
				"Schriften und Shader liest nativer Code des Spiels, über den ein Angriff deinen Computer erreichen kann. Lade sie nur, wenn du dem Server vertraust."));
		if (shaders > 0 || !fonts.isEmpty()) s.append("\n\n").append(Text.get(
				"Without them the pack keeps everything else; the game uses its own fonts and shaders instead.",
				"Ohne sie behält das Paket alles andere; das Spiel nimmt stattdessen seine eigenen Schriften und Shader."));
		return s.toString();
	}

	private void choose(ServerPacks.Choice choice) {
		if (answered) return;
		answered = true;
		answer.chosen(choice, rememberBox != null && rememberBox.selected());
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}
}
