# Utily Shield 0.1.0 Alpha

The first alpha of Utily Shield: protection against malicious resource packs, starting with fonts.

## New

- **Font protection (Minecraft2Shell)**: every font from a resource pack loads without hinting (`FT_LOAD_NO_HINTING` and `FT_LOAD_NO_AUTOHINT`), so FreeType never runs the font's hinting programs, where the Minecraft2Shell attack runs
- **No way around it**: fonts that FreeType treats as "tricky" by their family name, and would hint in any case, are not loaded
- **Every pack source**: your resource pack folder, server resource packs and world resource packs
- **In the background**: no menu and no prompts, resource packs keep working
- **Minecraft 1.21 to 26.4**: one jar per version, Fabric Loader 0.17 or newer, no Fabric API needed
- **With Utily or on its own**: with Utily installed, Shield shows up as part of Utily

## Good to know

- Text in fonts from resource packs looks a little softer without hinting. Minecraft's own fonts are bitmaps and stay the same.
- Shield is an extra layer, not a replacement for updates: keep Minecraft and your mods up to date and accept resource packs only from servers you trust.
- This is an alpha. Shaders, images and sounds from packs are not covered yet. Next comes a sandbox that runs FreeType closed off.
- Open source under GPL-3.0.
