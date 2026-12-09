# Utily Shield

A Fabric mod that protects your computer from resource packs that attack the game's native code. It is an official
addon of [Utily](https://github.com/utilymc/Utily) and also works on its own. With Utily installed it shows up as part
of Utily.

Utily Shield is open source under the [GNU General Public License v3.0](LICENSE) (GPL-3.0-only).

## What it does

| Protection | How |
| --- | --- |
| Fonts ([Minecraft2Shell](https://wurst.wiki/minecraft2shell)) | Every glyph of a TrueType font loads with `FT_LOAD_NO_HINTING` and `FT_LOAD_NO_AUTOHINT`, so FreeType never runs the font's hinting programs (`fpgm`, `prep` and the glyph instructions), where the attack runs. Fonts that FreeType would hint in any case are not loaded: FreeType treats some fonts as "tricky" by their family name alone and drops `FT_LOAD_NO_HINTING` for them, so a font could pretend to be one. |
| Server resource packs | Before Minecraft loads a pack a server sent, Shield looks for fonts (by their first bytes, whatever the file is called) and shaders inside. If there are any, it asks: **load without fonts and shaders** (the pack keeps everything else, the game uses its own fonts and shaders), **load everything**, or **decline the pack**. The choice can be remembered per server in `config/utily-shield.json`; delete an entry there to be asked again. Packs without fonts and shaders load as before. |

Text in fonts from resource packs looks a little softer without hinting. Minecraft's own fonts are bitmaps and stay
the same.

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
gradlew buildAll              one jar per Minecraft version into build/release (version 0.1.0-0.dev+<commit>)
gradlew buildAll -Prelease    the same with the plain version
```

Gradle runs on Java 25 (`gradle/gradle-daemon-jvm.properties`); 1.21.x compiles for Java 21, 26.x for Java 25. The
code in `src/` is the same for every version; `versions/<mc>/` names the Minecraft version and picks the small
variant in `src/variants/` it needs (where the current screen lives).
