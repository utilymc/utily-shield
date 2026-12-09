package dev.utily.shield;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * What a resource pack brings that runs through native code: font files (read by FreeType) and shaders (compiled by
 * the graphics driver, on 26.2+ first by shaderc). Only the zip's directory and the first bytes of font files are
 * read; nothing is parsed.
 */
public final class PackScan {
	private PackScan() {}

	/** Fonts found (file names) and how many shader files. */
	public record Risk(List<String> fonts, int shaders) {
		public static final Risk NONE = new Risk(List.of(), 0);

		public boolean any() {
			return !fonts.isEmpty() || shaders > 0;
		}
	}

	/** {@code assets/<namespace>/font/…} or {@code …/shaders/…}, also inside overlay folders. */
	private static final Pattern RESOURCE = Pattern.compile("^(?:.*/)?assets/[^/]+/(font|shaders)/(.+)$");

	public static Risk scan(Path zip) {
		List<String> fonts = new ArrayList<>();
		int shaders = 0;
		try (ZipFile z = new ZipFile(zip.toFile())) {
			Enumeration<? extends ZipEntry> entries = z.entries();
			while (entries.hasMoreElements()) {
				ZipEntry e = entries.nextElement();
				if (e.isDirectory()) continue;
				Matcher m = RESOURCE.matcher(e.getName().replace('\\', '/').toLowerCase(Locale.ROOT));
				if (!m.matches()) continue;
				if (m.group(1).equals("shaders")) shaders++;
				else if (!m.group(2).endsWith(".json") && isFont(z, e)) fonts.add(m.group(2));
			}
		} catch (IOException e) {
			// Minecraft reports a broken zip itself; there is nothing of it to load
			Shield.LOG.warn("Could not read server resource pack {}", zip, e);
			return Risk.NONE;
		}
		return new Risk(List.copyOf(fonts), shaders);
	}

	/**
	 * Whether a file starts like a font FreeType opens: TrueType, OpenType, a collection or WOFF. Minecraft's
	 * TrueType provider loads a file by the name the font's JSON gives, whatever its extension, so the extension
	 * says nothing. Unifont's .zip files (read in Java) do not count.
	 */
	private static boolean isFont(ZipFile z, ZipEntry e) throws IOException {
		byte[] head = new byte[4];
		int n;
		try (InputStream in = z.getInputStream(e)) {
			n = in.readNBytes(head, 0, 4);
		}
		if (n < 4) return false;
		int magic = (head[0] & 0xFF) << 24 | (head[1] & 0xFF) << 16 | (head[2] & 0xFF) << 8 | head[3] & 0xFF;
		return magic == 0x00010000   // TrueType
				|| magic == 0x74727565  // "true" (Apple TrueType)
				|| magic == 0x4F54544F  // "OTTO" (OpenType with CFF)
				|| magic == 0x74746366  // "ttcf" (collection)
				|| magic == 0x74797031  // "typ1"
				|| magic == 0x774F4646  // "wOFF"
				|| magic == 0x774F4632; // "wOF2"
	}
}
