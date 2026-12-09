package dev.utily.shield;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * {@code config/utily-shield.json}: what the player chose to remember per server for resource packs with fonts or
 * shaders ({@code "allow"}, {@code "strip"} or {@code "decline"}). Delete an entry to be asked again.
 */
public final class ShieldConfig {
	private ShieldConfig() {}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Map<String, ServerPacks.Choice> servers = new TreeMap<>();
	private static boolean loaded;

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("utily-shield.json");
	}

	public static synchronized ServerPacks.Choice remembered(String server) {
		load();
		return servers.get(server);
	}

	public static synchronized void remember(String server, ServerPacks.Choice choice) {
		load();
		servers.put(server, choice);
		JsonObject root = new JsonObject();
		JsonObject s = new JsonObject();
		servers.forEach((k, v) -> s.addProperty(k, v.name().toLowerCase(Locale.ROOT)));
		root.add("servers", s);
		try {
			Files.createDirectories(file().getParent());
			try (Writer w = Files.newBufferedWriter(file(), StandardCharsets.UTF_8)) {
				GSON.toJson(root, w);
			}
		} catch (Exception e) {
			Shield.LOG.warn("Could not save {}", file(), e);
		}
	}

	private static void load() {
		if (loaded) return;
		loaded = true;
		if (!Files.isRegularFile(file())) return;
		try (Reader r = Files.newBufferedReader(file(), StandardCharsets.UTF_8)) {
			JsonObject root = GSON.fromJson(r, JsonObject.class);
			if (root == null || !root.has("servers")) return;
			root.getAsJsonObject("servers").entrySet().forEach(e -> {
				try {
					servers.put(e.getKey(), ServerPacks.Choice.valueOf(e.getValue().getAsString().toUpperCase(Locale.ROOT)));
				} catch (Exception ignored) {
					// unknown value: ask again
				}
			});
		} catch (Exception e) {
			Shield.LOG.warn("Could not read {}", file(), e);
		}
	}
}
