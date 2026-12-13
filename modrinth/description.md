# Utily Shield

**Play what you want. Your game stays safe.**

Utily Shield is a Fabric mod that secures your Minecraft against attacks from outside, such as malicious resource packs and the **Minecraft2Shell** font exploit. Whatever the game reads from them goes through a sandbox, closed off from your computer, so an attack stays inside it. It runs in the background: no menu, no prompts, and everything keeps working. An official addon of [Utily](https://utilymc.net/utily/) that also works on its own.

> **Alpha.** 0.1.0 is the first public version. It puts fonts in the sandbox; shaders, images and sounds follow (see the roadmap below).

## What it does

- **Fonts in the sandbox**: fonts from resource packs never reach the game's own FreeType. Shield runs FreeType compiled to WebAssembly in a sandbox inside Java, so an attack like Minecraft2Shell cannot get out of it.
- **Text looks the same**: the sandbox draws fonts exactly like Minecraft does, hinting included.
- **Every source**: your resource pack folder, server resource packs and world resource packs.
- **In the background**: nothing to set up and nothing to click.

## Why a sandbox

Minecraft hands what it gets from outside to native libraries written in C: FreeType for fonts, a shader compiler for shaders, decoders for images and sounds. A bug in one of them can let a crafted file run code on your computer. Shield does not try to spot bad files one by one. It runs these libraries in a sandbox, where a bug stays a bug and never reaches your PC. Fonts are the first part, the rest of the game follows step by step.

## Minecraft2Shell

Minecraft2Shell is a remote code execution exploit in Minecraft Java Edition, made public in November 2026. A crafted TrueType font in a resource pack makes FreeType, which Minecraft uses to draw text, write outside its memory, which can run code on your computer. Loading such a pack is enough, for example a server resource pack.

- **Affected**: Java Edition from 1.20.5 (snapshot 24w03a) on, on Windows, macOS and Linux.
- **The fix upstream**: FreeType 2.15.0. Whether every Minecraft release already ships it has not been officially confirmed.
- **Other fixes** switch font hinting off. That can be bypassed, because FreeType hints some fonts anyway because of their family name. Shield does not rely on that: the whole font runs in the sandbox.
- **Shield is an extra layer**, not a replacement for updates: keep Minecraft and your mods up to date and accept resource packs only from servers you trust.

## Versions

Every Minecraft release from **1.21 to 26.4**, one file per version. Needs Fabric Loader 0.17 or newer, nothing else: no Fabric API.

## Roadmap

| | |
| --- | --- |
| **Now**: 0.1.0 Alpha | Fonts in the sandbox, for every pack |
| **Next** | Shaders, also Iris shader packs: compiled in the sandbox before the graphics driver sees them |
| **Planned** | Images and sounds, and an API so other mods can put their content in the sandbox too |
| **Later** | Forge, NeoForge and Quilt |

## Good to know

- **Open source** under GPL-3.0: [source code on GitHub](https://github.com/utilymc/utily-shield)
- **With Utily**: Utily shows Shield as part of its own menu. Without Utily, Shield works the same.
- **Website**: [utilymc.net/shield](https://utilymc.net/shield/)
- **Questions and bug reports**: [Discord](https://discord.gg/wwQMVzz7cc) or [GitHub issues](https://github.com/utilymc/utily-shield/issues)
