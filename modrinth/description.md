# Utily Shield

**Resource packs work. Your PC stays safe.**

Utily Shield is a Fabric mod that protects your computer from resource packs that attack Minecraft's native code, such as the **Minecraft2Shell** font exploit. It runs in the background: no menu, no prompts, and your resource packs keep working. An official addon of [Utily](https://utilymc.net/utily/) that also works on its own.

> **Alpha.** 0.1.0 is the first public version. It covers fonts; shaders, images and sounds from packs come later (see the roadmap below).

## What it does

- **Font protection**: every font from a resource pack loads without hinting (`FT_LOAD_NO_HINTING` and `FT_LOAD_NO_AUTOHINT`), so FreeType never runs the font's hinting programs, where the attack runs.
- **No way around it**: FreeType treats some fonts as "tricky" by their family name alone and hints them anyway. Shield does not load such fonts, so a malicious font cannot slip past by claiming a tricky name.
- **Every pack source**: your resource pack folder, server resource packs and world resource packs.
- **In the background**: nothing to set up and nothing to click.

Text in fonts from resource packs looks a little softer without hinting. Minecraft's own fonts are bitmaps and stay the same.

## Minecraft2Shell

Minecraft2Shell is a remote code execution exploit in Minecraft Java Edition, made public in November 2026. A crafted TrueType font in a resource pack makes FreeType, which Minecraft uses to draw text, write outside its memory, which can run code on your computer. Loading such a pack is enough, for example a server resource pack.

- **Affected**: Java Edition from 1.20.5 (snapshot 24w03a) on, on Windows, macOS and Linux.
- **The fix upstream**: FreeType 2.15.0. Whether every Minecraft release already ships it has not been officially confirmed.
- **Shield is an extra layer**, not a replacement for updates: keep Minecraft and your mods up to date and accept resource packs only from servers you trust.

## Versions

Every Minecraft release from **1.21 to 26.4**, one file per version. Needs Fabric Loader 0.17 or newer, nothing else: no Fabric API.

## Roadmap

| | |
| --- | --- |
| **Now**: 0.1.0 Alpha | Font protection for every pack |
| **Next** | Fonts in a sandbox: FreeType runs closed off |
| **Planned** | Shaders (also Iris shader packs), images and sounds, an API for other mods |
| **Later** | Forge, NeoForge and Quilt |

## Good to know

- **Open source** under GPL-3.0: [source code on GitHub](https://github.com/utilymc/utily-shield)
- **With Utily**: Utily shows Shield as part of its own menu. Without Utily, Shield works the same.
- **Website**: [utilymc.net/shield](https://utilymc.net/shield/)
- **Questions and bug reports**: [Discord](https://discord.gg/wwQMVzz7cc) or [GitHub issues](https://github.com/utilymc/utily-shield/issues)
