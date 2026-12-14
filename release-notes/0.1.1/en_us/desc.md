# Utily Shield 0.1.1 Alpha

A hotfix for 0.1.0: resource packs with a font that has no glyphs load again.

## Fixed

- **Resource packs with an empty font**: a pack whose TrueType font has a Unicode charmap but no glyphs (one without a `maxp` table, for example) was dropped as a whole. The font sandbox answered "no charmap", so Minecraft could not load its default font and removed the pack. The sandbox now asks FreeType itself, so it answers exactly like the game's own FreeType: such a font loads empty and the pack works as without Shield.

## Good to know

- Found in internal testing with server resource packs. The protection itself is unchanged: fonts from resource packs still never reach the game's own FreeType.
- To update, replace the 0.1.0 jar with the 0.1.1 jar for your Minecraft version (1.21 to 26.4, Fabric Loader 0.17 or newer, no Fabric API needed).
- Open source under GPL-3.0.
