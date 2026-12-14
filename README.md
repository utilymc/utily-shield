# Utily Shield

A Fabric mod that secures your game against attacks from outside on its native code, such as malicious resource
packs: what Minecraft reads from them goes through a sandbox, closed off from your computer. It runs in the
background: no menu, no questions, and everything keeps working. It is an official
addon of [Utily](https://github.com/utilymc/Utily) and also works on its own. With Utily installed it shows up as part
of Utily.

Utily Shield is open source under the [GNU General Public License v3.0](LICENSE) (GPL-3.0-only).

**Status:** 0.1.1 is the current alpha, a hotfix for 0.1.0. It puts fonts in the sandbox; shaders, images and sounds
follow (see the roadmap on [utilymc.net/shield](https://utilymc.net/shield/)). Release notes of 0.1.1:
[English](release-notes/0.1.1/en_us/desc.md), [German](release-notes/0.1.1/de_de/desc.md),
[French](release-notes/0.1.1/fr_fr/desc.md); of 0.1.0: [English](release-notes/0.1.0/en_us/desc.md).

## What it does

Minecraft hands what it gets from outside to native libraries written in C (FreeType for fonts, a shader compiler,
image and sound decoders). Shield runs these libraries compiled to WebAssembly in a sandbox inside Java
([Chicory](https://github.com/dylibso/chicory)), so a bug in them stays in the sandbox's memory and never reaches your
computer.

| Part of the game | Status | How |
| --- | --- | --- |
| Fonts ([Minecraft2Shell](https://wurst.wiki/minecraft2shell)) | 0.1.0 | TrueType fonts from resource packs never reach the game's native FreeType. FreeType 2.15.0 runs as WebAssembly (`sandbox/`, built by `.github/workflows/freetype-wasm.yml`) and answers every FreeType call Minecraft makes for that font, hinting included, so text looks the same. Fonts that another mod opens in native FreeType itself load with `FT_LOAD_NO_HINTING` and `FT_LOAD_NO_AUTOHINT`. |
| Shaders (also Iris) | Next | Compiled in the sandbox before the graphics driver sees them. |
| Images, sounds | Planned | Decoded in the sandbox. |
| API for other mods | Planned | Other mods put their content in the sandbox too. |

## Minecraft versions

Every release from 1.21 to 26.4 (1.21, 1.21.1 … 1.21.11, 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4), one jar each, with
Fabric Loader 0.17 or newer. No Fabric API needed.

## Roadmap

| Loader | Status |
| --- | --- |
| Fabric | Done |
| Forge | Planned |
| NeoForge | Planned |
| Quilt | Planned |

## Build

```
gradlew buildAll              one jar per Minecraft version into build/release (version 0.1.1-0.dev+<commit>)
gradlew buildAll -Prelease    the same with the plain version
```

## Tests

```
gradlew :sandbox:test        the font sandbox without Minecraft: a hinted glyph, many glyphs, random bytes and
                             broken fonts that fail cleanly or trap inside the sandbox
node smoketest/run.mjs       the game itself, every version (or name some: node smoketest/run.mjs 1.21 26.4)
```

The smoke test starts each Minecraft version in a folder of its own (`versions/<mc>/run/smoketest`) with a resource
pack whose TrueType font replaces Minecraft's default font, and a second, broken font. It checks the log (the sandbox
starts, the pack font is opened in it, the broken font is refused, nothing else fails), saves a screenshot of the
title screen and quits by itself. Results and screenshots go to `build/smoketest/`. It uses Arial from Windows; pass
another font with `--font <file.ttf>`. The small mod in `smoketest/` that does this is never part of a release jar.

Gradle runs on Java 25 (`gradle/gradle-daemon-jvm.properties`); 1.21.x compiles for Java 21, 26.x for Java 25. The
code in `src/` is the same for every version; `versions/<mc>/` only names the Minecraft version.
