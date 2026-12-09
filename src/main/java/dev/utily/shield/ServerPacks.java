package dev.utily.shield;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.server.PackReloadConfig;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Resource packs a server sends: before Minecraft loads them, Utily Shield looks for fonts and shaders inside. If
 * there are any, it asks the player whether to load them, load the pack without them, or decline the pack, unless a
 * choice was remembered for this server. Packs without fonts and shaders load as before.
 */
public final class ServerPacks {
	private ServerPacks() {}

	public enum Choice {
		/** Load the pack as it is. */
		ALLOW,
		/** Load the pack without its {@code font/} and {@code shaders/} folders. */
		STRIP,
		/** Do not load the pack (Minecraft tells the server it failed). */
		DECLINE
	}

	/** Choices for downloaded packs (by file, which is named after the pack's hash), for as long as the game runs. */
	private static final Map<Path, Choice> decided = new ConcurrentHashMap<>();
	/** Packs to load without fonts and shaders, by the id Minecraft gives the server pack. */
	private static final Set<String> stripped = ConcurrentHashMap.newKeySet();

	/** The reload waiting for the player's answer (the latest one, if the server sends more while asking). */
	private static Runnable pendingLoad, pendingDecline;
	private static boolean asking;

	/**
	 * Called right before Minecraft loads the server's packs. Returns true when Shield holds the reload back to ask
	 * first; {@code load} or {@code decline} then carry on once the player chose.
	 */
	public static boolean hold(List<PackReloadConfig.IdAndPath> packs, Runnable load, Runnable decline) {
		Map<PackReloadConfig.IdAndPath, PackScan.Risk> open = new LinkedHashMap<>();
		for (PackReloadConfig.IdAndPath p : packs) {
			Choice c = decided.get(p.path());
			if (c != null) {
				mark(p, c);
				continue;
			}
			PackScan.Risk risk = PackScan.scan(p.path());
			if (risk.any()) open.put(p, risk);
			else decided.put(p.path(), Choice.ALLOW);
		}
		if (open.isEmpty()) return false;

		String server = serverKey();
		Choice remembered = ShieldConfig.remembered(server);
		if (remembered != null) {
			Shield.LOG.info("Server resource pack with fonts or shaders from {}: {} (remembered)", server, remembered.name().toLowerCase(Locale.ROOT));
			apply(open.keySet(), remembered);
			if (remembered != Choice.DECLINE) return false;
			Minecraft.getInstance().execute(decline);
			return true;
		}

		pendingLoad = load;
		pendingDecline = decline;
		if (asking) return true;
		asking = true;
		List<String> fonts = new ArrayList<>();
		int shaders = 0;
		for (PackScan.Risk r : open.values()) {
			fonts.addAll(r.fonts());
			shaders += r.shaders();
		}
		Set<PackReloadConfig.IdAndPath> asked = open.keySet();
		Minecraft mc = Minecraft.getInstance();
		int shaderCount = shaders;
		mc.execute(() -> {
			var previous = Screens.current(mc);
			Screens.open(mc, new PackPromptScreen(serverName(), fonts, shaderCount, (choice, remember) -> {
				asking = false;
				apply(asked, choice);
				if (remember) ShieldConfig.remember(server, choice);
				Shield.LOG.info("Server resource pack with fonts or shaders from {}: {}", server, choice.name().toLowerCase(Locale.ROOT));
				Screens.open(mc, previous);
				Runnable next = choice == Choice.DECLINE ? pendingDecline : pendingLoad;
				pendingLoad = pendingDecline = null;
				if (next != null) next.run();
			}));
		});
		return true;
	}

	private static void apply(Set<PackReloadConfig.IdAndPath> packs, Choice choice) {
		for (PackReloadConfig.IdAndPath p : packs) {
			decided.put(p.path(), choice);
			mark(p, choice);
		}
	}

	private static void mark(PackReloadConfig.IdAndPath p, Choice choice) {
		if (choice == Choice.STRIP) stripped.add(p.id().toString());
		else stripped.remove(p.id().toString());
	}

	/**
	 * Whether a resource of a loaded pack is hidden: {@code font/} and {@code shaders/} of server packs loaded without
	 * them. Server packs have ids like {@code server/0000002A/<uuid>}.
	 */
	public static boolean hidden(String packId, String path) {
		if (!path.startsWith("font/") && !path.startsWith("shaders/")) return false;
		return mayHide(packId);
	}

	/** Whether this pack is one Shield loads without fonts and shaders. */
	public static boolean mayHide(String packId) {
		if (stripped.isEmpty() || !packId.startsWith("server/")) return false;
		return stripped.contains(packId.substring(packId.lastIndexOf('/') + 1));
	}

	/** The server's address in lower case, or "local" for a pack of a singleplayer world. */
	private static String serverKey() {
		ServerData s = Minecraft.getInstance().getCurrentServer();
		return s == null || s.ip == null || s.ip.isBlank() ? "local" : s.ip.trim().toLowerCase(Locale.ROOT);
	}

	private static String serverName() {
		ServerData s = Minecraft.getInstance().getCurrentServer();
		if (s == null) return Text.get("this world", "diese Welt");
		return s.name == null || s.name.isBlank() ? s.ip : s.name;
	}
}
