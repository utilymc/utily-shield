# Utily Shield on Modrinth

Everything for Utily Shield's project page on Modrinth and for the text of each release (on Modrinth and on GitHub).
The pictures are designed in a design canvas in Utily's look (its colours, bevels, pixel font and 8 × 8 icons, the
Shield logo) and rendered as static pictures; they are served from this repository
(`raw.githubusercontent.com/utilymc/utily-shield/main/modrinth/images/…`), so they show once it is pushed.

```
node tools/modrinth.mjs texts 0.1.0     description.md on the project page, release-0.1.0.md as the changelog of every 0.1.0 version
node tools/modrinth.mjs release 0.1.0   uploads the jars of a new version (with release-<version>.md as changelog)
```

## Project

| Field | Value |
| --- | --- |
| Name | Utily Shield |
| Slug | `utily-shield` |
| Icon | `images/icon.png` |
| Environment | Client: required · Server: unsupported |
| Loader | Fabric (Fabric Loader 0.17 or newer, no Fabric API) |
| Versions | One Modrinth version per jar: `0.1.0+1.21` … `0.1.0+26.4`, each with its own game version, channel Alpha |
| Source | https://github.com/utilymc/utily-shield |
| License | `GPL-3.0-only` |

## Texts

- `description.md` is the page body: the header, buttons to the source code and the release notes, "At a glance", one
  header per section, the roadmap. Every picture links to its place on the website (utilymc.net/shield) or GitHub, and
  every picture has a plain text under it.
- `release-<version>.md` is the changelog of a version on Modrinth and the text of its GitHub release: the version's
  banner, then a slim divider per part (New, Good to know). It says the same as `release-notes/<version>/en_us/desc.md`.

## Pictures

| File | Where |
| --- | --- |
| `header.png` | Top of the description: the glass sandbox at night with logo, name, tagline and tags |
| `button-source.png`, `button-notes.png` | Link buttons under the intro, to GitHub and the download page |
| `glance.png` | "At a glance": every part as a tile, the coming ones marked Soon |
| `section-*.png` | One header per section |
| `roadmap.png` | "Roadmap": 0.1.0 Alpha now, shaders next, then images, sounds, the API and more loaders |
| `release-<version>.png` | Top of a release text: the version's banner |
| `release-<version>-new.png`, `release-<version>-notes.png` | Slim dividers in a release text |
| `social-preview.png` | GitHub's social preview of the repository (1280 × 640, set by hand in the repository settings) |
| `icon.png` | Project icon |
