<img src="logo.png" alt="Wand of Variance" width="520">

# Branding

The logo, banners, diagrams, section headers and badges for Wand of Variance.
They are all drawn in code, from the HTML pages in [`src/`](src), and rendered
to PNG with Chromium, so they stay crisp and can be re-rendered when something
changes.

## Assets

| File | Size | Used for |
| --- | --- | --- |
| [`icon.png`](icon.png) | 512 × 512 | Project avatar on CurseForge |
| [`icon.gif`](icon.gif) | 512 × 512 | The same icon, animated. Its first frame is `icon.png` |
| [`logo.png`](logo.png) | 1298 × 300 | Icon and wordmark, transparent background |
| [`banner.png`](banner.png) | 1600 × 512 | Hero banner at the top of the README and the CurseForge page |
| [`how-it-works.png`](how-it-works.png) | 1600 × 432 | The four steps from opening the wand to casting it |
| [`recipe.png`](recipe.png) | 1120 × 528 | The crafting recipe |
| [`footer.png`](footer.png) | 1600 × 208 | Closing banner |
| [`headers/`](headers) | 1600 × 160 | Section headers |
| [`badges/`](badges) | 80 px high | Download, loader, LTS version, license and dependency badges. Show them at `height="40"` |
| [`../common/src/main/resources/wandofvariance.png`](../common/src/main/resources/wandofvariance.png) | 256 × 256 | The in-game mod icon (mod list, Mod Menu) |

The full-width images share the same width, so they line up when shown at 100%.
The badges are rendered at twice their display size so they stay sharp on
high-density screens.

## Where they're used

- [`README.md`](../README.md) uses relative paths.
- [`curseforge.html`](../curseforge.html) (pasted into CurseForge's description
  editor in source mode) loads the images from
  `https://raw.githubusercontent.com/ISenseHostility/WandOfVariance/HEAD/branding/…`
  (`HEAD` is the repository's default branch), so they only show up once this
  folder is on the default branch.

## Rendering

```bash
cd branding
npm install
npx playwright install chromium
npm run render              # everything
npm run render -- headers/  # only outputs whose path contains "headers/"
```

[`render.js`](render.js) lists every output: to add a section header or a badge,
add a line to its `headers` or `badges` list and run the render again. For a new
version line, change `versions` in the `lts-versions` badge.

| Source | What it draws |
| --- | --- |
| [`src/lib/pixel.js`](src/lib/pixel.js) | Palette, sprites (wand, blocks, sparkles, section icons) and helpers for dithered gradients, glows and frames. The 32 × 32 mod icon is `PX.icon()` |
| [`src/lib/base.css`](src/lib/base.css) | Fonts, the wordmark styles and chips |
| [`src/icon.html`](src/icon.html) | The mod icon, `?scale=` sets the size |
| [`src/logo.html`](src/logo.html) | Icon and wordmark |
| [`src/banner.html`](src/banner.html) | The hero banner (200 × 64 pixel castle scene at 8×) |
| [`src/how-it-works.html`](src/how-it-works.html) | The four steps |
| [`src/recipe.html`](src/recipe.html) | The crafting recipe |
| [`src/header.html`](src/header.html) | Section headers, `?title=…&icon=…` |
| [`src/badge.html`](src/badge.html) | Badges, `?kind=platform\|loader\|requires\|lts\|license` |
| [`src/footer.html`](src/footer.html) | The footer |

## Palette

| Name | Hex | Use |
| --- | --- | --- |
| Ink | `#1a0b1b` | Outlines |
| Plum | `#4b1e4b` | Panels, badges, headers, the night sky |
| Mist | `#f3eaf6` | Text |
| Pink | `#f5b9ec` | Captions on badges |
| Glow | `#f6ec5c` | Accent colour, "Variance" in the wordmark, sparkles, the light in the wand |
| Silver | `#b9c9c9` | "Wand of" in the wordmark, the wand's head |
| Wood | `#7a4540` | The wand's handle |
| Stone | `#84848d` | Building blocks |
| Moss | `#6f9a3c` | Mossy blocks |

## Credits

- Fonts: [Jersey 10](https://fonts.google.com/specimen/Jersey+10),
  [Silkscreen](https://fonts.google.com/specimen/Silkscreen) and
  [Pixelify Sans](https://fonts.google.com/specimen/Pixelify+Sans), under the
  SIL Open Font License 1.1 (see [`src/fonts/OFL.txt`](src/fonts/OFL.txt)).
- CurseForge and GitHub glyphs: [Simple Icons](https://simpleicons.org/)
  (CC0). The names and logos belong to their owners.
- Everything else (pixel art, layouts, item textures) is part of Wand of
  Variance, under the [MIT License](../LICENSE).
