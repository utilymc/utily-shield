[![Utily Shield 0.1.0, the first alpha](https://raw.githubusercontent.com/utilymc/utily-shield/main/modrinth/images/release-0.1.0.png)](https://utilymc.net/shield/download/#v0.1.0)

**Utily Shield 0.1.0 Alpha** is the first alpha of Utily Shield, which secures your game against attacks from outside. It starts with fonts, the target of Minecraft2Shell. Below is what it brings; every version and file is on the [download page](https://utilymc.net/shield/download/).

---

[![New](https://raw.githubusercontent.com/utilymc/utily-shield/main/modrinth/images/release-0.1.0-new.png)](https://utilymc.net/shield/#does)

- **Fonts in the sandbox (Minecraft2Shell)**: fonts from resource packs never reach the game's own FreeType. Shield runs FreeType 2.15.0 compiled to WebAssembly in a sandbox inside Java, so an attack stays inside it.
- **Text looks the same**: the sandbox draws fonts like Minecraft does, hinting included.
- **Every source**: your resource pack folder, server resource packs and world resource packs.
- **In the background**: no menu and no prompts, everything keeps working.
- **Minecraft 1.21 to 26.4**: one jar per version, Fabric Loader 0.17 or newer, no Fabric API needed.
- **With Utily or on its own**: with Utily installed, Shield shows up as part of Utily.

[![Good to know](https://raw.githubusercontent.com/utilymc/utily-shield/main/modrinth/images/release-0.1.0-notes.png)](https://utilymc.net/shield/#faq)

- Fonts that another mod opens in FreeType itself load without hinting (`FT_LOAD_NO_HINTING` and `FT_LOAD_NO_AUTOHINT`), so FreeType never runs their hinting programs.
- Shield is an extra layer, not a replacement for updates: keep Minecraft and your mods up to date and accept resource packs only from servers you trust.
- This is an alpha. Shaders, images and sounds are not in the sandbox yet; shaders come next.
- Open source under GPL-3.0: [source code on GitHub](https://github.com/utilymc/utily-shield).
