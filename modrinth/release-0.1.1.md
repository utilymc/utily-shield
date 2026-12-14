[![Utily Shield 0.1.1, a hotfix](https://raw.githubusercontent.com/utilymc/utily-shield/main/modrinth/images/release-0.1.1.png)](https://utilymc.net/shield/download/#v0.1.1)

**Utily Shield 0.1.1 Alpha** is a hotfix for 0.1.0: resource packs with a font that has no glyphs load again. Every version and file is on the [download page](https://utilymc.net/shield/download/).

---

[![Fixed](https://raw.githubusercontent.com/utilymc/utily-shield/main/modrinth/images/release-0.1.1-fixed.png)](https://utilymc.net/shield/#does)

- **Resource packs with an empty font**: a pack whose TrueType font has a Unicode charmap but no glyphs (one without a `maxp` table, for example) was dropped as a whole. The font sandbox answered "no charmap", so Minecraft could not load its default font and removed the pack. The sandbox now asks FreeType itself, so it answers exactly like the game's own FreeType: such a font loads empty and the pack works as without Shield.

[![Good to know](https://raw.githubusercontent.com/utilymc/utily-shield/main/modrinth/images/release-0.1.1-notes.png)](https://utilymc.net/shield/#faq)

- Found in internal testing with server resource packs. The protection itself is unchanged: fonts from resource packs still never reach the game's own FreeType.
- To update, replace the 0.1.0 jar with the 0.1.1 jar for your Minecraft version (1.21 to 26.4, Fabric Loader 0.17 or newer, no Fabric API needed).
- Open source under GPL-3.0: [source code on GitHub](https://github.com/utilymc/utily-shield).
