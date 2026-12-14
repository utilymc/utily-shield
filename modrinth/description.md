[![Utily Shield: Play what you want. Your game stays safe.](https://raw.githubusercontent.com/utilymc/utily-shield/main/modrinth/images/header.png)](https://utilymc.net/shield/)

**Utily Shield** is a Fabric mod that secures your Minecraft against attacks from outside, such as malicious resource packs and the **Minecraft2Shell** font exploit. Whatever the game reads from them goes through a sandbox, closed off from your computer, so an attack stays inside it. It runs in the background: no menu, no prompts, and everything keeps working. An official addon of [Utily](https://utilymc.net/utily/) that also works on its own.

[![Source code](https://raw.githubusercontent.com/utilymc/utily-shield/main/modrinth/images/button-source.png)](https://github.com/utilymc/utily-shield) [![Release notes](https://raw.githubusercontent.com/utilymc/utily-shield/main/modrinth/images/button-notes.png)](https://utilymc.net/shield/download/)

> **Alpha.** 0.1.1 is the current version, a hotfix for 0.1.0. It puts fonts in the sandbox; shaders, images and sounds follow (see the roadmap below).

## At a glance

[![Everything Utily Shield does at a glance](https://raw.githubusercontent.com/utilymc/utily-shield/main/modrinth/images/glance.png)](https://utilymc.net/shield/#does)

- Runs on every Minecraft release from **1.21 to 26.4** with **Fabric** (Fabric Loader 0.17 or newer). No Fabric API needed.
- Client side only. Servers don't need it.
- One file per Minecraft version: pick the one that matches your game.

[![Fonts in the sandbox](https://raw.githubusercontent.com/utilymc/utily-shield/main/modrinth/images/section-fonts.png)](https://utilymc.net/shield/#does)

- Fonts from resource packs **never reach the game's own FreeType**. Shield runs FreeType 2.15.0 compiled to WebAssembly in a sandbox inside Java, so an attack like Minecraft2Shell cannot get out of it.
- **Text looks the same**: the sandbox draws fonts exactly like Minecraft does, hinting included.

[![Every pack source](https://raw.githubusercontent.com/utilymc/utily-shield/main/modrinth/images/section-sources.png)](https://utilymc.net/shield/#does)

- **Your resource pack folder**, **server resource packs** and **world resource packs**: every font goes through the sandbox, wherever it comes from.

[![Runs in the background](https://raw.githubusercontent.com/utilymc/utily-shield/main/modrinth/images/section-background.png)](https://utilymc.net/shield/#does)

- **Nothing to set up and nothing to click.** No menu, no prompts: packs load as they are and keep working.

[![Why a sandbox](https://raw.githubusercontent.com/utilymc/utily-shield/main/modrinth/images/section-sandbox.png)](https://utilymc.net/shield/#faq)

Minecraft hands what it gets from outside to native libraries written in C: FreeType for fonts, a shader compiler for shaders, decoders for images and sounds. A bug in one of them can let a crafted file run code on your computer. Shield does not try to spot bad files one by one. It runs these libraries in a sandbox, where a bug stays a bug and never reaches your PC. Fonts are the first part, the rest of the game follows step by step.

[![Minecraft2Shell](https://raw.githubusercontent.com/utilymc/utily-shield/main/modrinth/images/section-minecraft2shell.png)](https://utilymc.net/shield/#faq)

Minecraft2Shell is a remote code execution exploit in Minecraft Java Edition, made public in November 2026. A crafted TrueType font in a resource pack makes FreeType, which Minecraft uses to draw text, write outside its memory, which can run code on your computer. Loading such a pack is enough, for example a server resource pack.

- **Affected**: Java Edition from 1.20.5 (snapshot 24w03a) on, on Windows, macOS and Linux.
- **The fix upstream**: FreeType 2.15.0. Whether every Minecraft release already ships it has not been officially confirmed.
- **Other fixes** switch font hinting off. That can be bypassed, because FreeType hints some fonts anyway because of their family name. Shield does not rely on that: the whole font runs in the sandbox.
- **Shield is an extra layer**, not a replacement for updates: keep Minecraft and your mods up to date and accept resource packs only from servers you trust.

## Roadmap

[![Utily Shield roadmap: 0.1.0 Alpha now, shaders next](https://raw.githubusercontent.com/utilymc/utily-shield/main/modrinth/images/roadmap.png)](https://utilymc.net/shield/#roadmap)

- **Now**, 0.1.0 Alpha: fonts in the sandbox, for every pack.
- **Next**: shaders, also Iris shader packs, compiled in the sandbox before the graphics driver sees them.
- **Planned**: images and sounds, and an API so other mods can put their content in the sandbox too.
- **Later**: Forge, NeoForge and Quilt.

[![Utily and on its own](https://raw.githubusercontent.com/utilymc/utily-shield/main/modrinth/images/section-utily.png)](https://utilymc.net/utily/)

- **With Utily**: Utily shows Shield as part of its own menu.
- **On its own**: without Utily, Shield works exactly the same.

[![Open source](https://raw.githubusercontent.com/utilymc/utily-shield/main/modrinth/images/section-source.png)](https://github.com/utilymc/utily-shield)

- **Open source** under GPL-3.0: [source code on GitHub](https://github.com/utilymc/utily-shield).
- **Website**: [utilymc.net/shield](https://utilymc.net/shield/)
- **Questions and bug reports**: [Discord](https://discord.gg/wwQMVzz7cc) or [GitHub issues](https://github.com/utilymc/utily-shield/issues)
