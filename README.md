<div align="center">

<img src="branding/banner.gif" alt="Wand of Variance: one cast mixes your walls right up" width="100%">

[![CurseForge downloads](https://img.shields.io/curseforge/dt/1251630?style=for-the-badge&logo=curseforge&logoColor=white&label=CurseForge&labelColor=2a122b&color=f16436)](https://www.curseforge.com/minecraft/mc-mods/wand-of-variance)
[![LTS: 1.20.1, 1.21.1 and 26.x](https://img.shields.io/badge/LTS-1.20.1%20%C2%B7%201.21.1%20%C2%B7%2026.x-d9b32b?style=for-the-badge&labelColor=2a122b)](#versions)
[![License: MIT](https://img.shields.io/badge/License-MIT-a34f9b?style=for-the-badge&labelColor=2a122b)](LICENSE)

<a href="https://www.curseforge.com/minecraft/mc-mods/wand-of-variance"><img src="branding/badges/curseforge.png" alt="Download on CurseForge" height="40"></a>
<a href="#versions"><img src="branding/badges/lts-versions.png" alt="LTS versions: 1.20.1, 1.21.1 and 26.x" height="40"></a>
<a href="LICENSE"><img src="branding/badges/license.png" alt="License: MIT" height="40"></a>
<br>
<a href="https://fabricmc.net/use/"><img src="branding/badges/fabric.png" alt="Runs on Fabric" height="40"></a>
<a href="https://files.minecraftforge.net/"><img src="branding/badges/forge.png" alt="Runs on Forge" height="40"></a>
<a href="https://neoforged.net/"><img src="branding/badges/neoforge.png" alt="Runs on NeoForge" height="40"></a>
<a href="https://www.curseforge.com/minecraft/mc-mods/balm"><img src="branding/badges/requires-balm.png" alt="Requires Balm" height="40"></a>

[How it works](#how-it-works) · [Recipe](#recipe) · [Versions](#versions) · [Installation](#installation) · [Configuration](#configuration) · [Compatibility](#compatibility) · [FAQ](#faq) · [Building](#building-from-source) · [Support](#support)

</div>

<a name="about"></a>
<img src="branding/headers/about.gif" alt="About" width="100%">

A big wall of one block looks flat. Mixing in other blocks by hand looks great, but takes forever. **Wand of Variance** does it in one cast: tell the wand which block to replace, pick **up to five blocks** to mix in, and right-click. Every matching block around the spot you aim at becomes a random one from your mix.

- **🎨 Your own mix:** up to five blocks, vanilla or modded. Put the same block in twice to see more of it.
- **🎯 Only what you picked:** windows, doors, floors and everything else in the area stay as they are.
- **🪜 Same shape:** stairs, slabs, logs and walls keep their direction and shape.
- **🏰 Big areas at once:** a cast covers 11 × 11 × 11 blocks, from up to 100 blocks away. Both are in the [config](#configuration).
- **⚖️ Fair in survival:** every block comes from your inventory, and you get the old one back. In creative it's free.
- **🧰 Set up once:** each wand remembers its own mix, so you can keep one per palette. Point at a wand in your inventory to see its blocks.

<a name="how-it-works"></a>
<img src="branding/headers/how-it-works.gif" alt="How it works" width="100%">

<img src="branding/how-it-works.gif" alt="Sneak and right-click to open the wand, pick the block to replace, fill the mix with up to five blocks, then right-click a wall to cast" width="100%">

1. **Sneak + right-click** with the wand to open its menu.
2. Put the block you want to **replace** in the slot on its own.
3. Fill the other five slots with the blocks to **mix in**. The menu only copies blocks, so you keep the ones you put in. Shift-click adds a block from your inventory, and clicking a slot with an empty hand clears it.
4. **Right-click** a wall, floor or roof. Done!

**Want to keep some of the original?** Add the block you're replacing to the mix as well. Those blocks stay where they are and don't cost anything.

**In survival** you need the blocks of your mix in your inventory or your other hand. For each block the wand places, you get the replaced one back (or it drops at your feet when you're full). The wand stops when it picks a block you've run out of, and tells you which one. Replacing powder snow also takes an empty bucket for each one.

<a name="recipe"></a>
<img src="branding/headers/recipe.gif" alt="Recipe" width="100%">

<div align="center">
<img src="branding/recipe.gif" alt="A nether star above a netherite scrap above a stick makes the Wand of Variance" width="560">
</div>

A **Nether Star**, a **Netherite Scrap** and a **Stick**, from top to bottom. The wand never wears out and doesn't burn in lava. In creative it's in the Tools & Utilities tab.

<a name="versions"></a>
<img src="branding/headers/versions.gif" alt="Versions" width="100%">

Every version below has **long-term support (LTS)**: new features and fixes come to all of them.

| Minecraft | Support | Fabric | Forge | NeoForge |
| --- | :-: | :-: | :-: | :-: |
| **26.4, 26.4.1** | 🛡️ LTS | ✅ | ✅ | ✅ |
| **26.3** | 🛡️ LTS | ✅ | ✅ | ✅ |
| **26.2** | 🛡️ LTS | ✅ | ❌ | ✅ |
| **26.1, 26.1.1, 26.1.2** | 🛡️ LTS | ✅ | ✅ from 26.1.1 | ✅ |
| **1.21.1** | 🛡️ LTS | ✅ | ✅ | ✅ |
| **1.20.1** | 🛡️ LTS | ✅ | ✅ | ✅ (the Forge jar) |
| 1.21.5 | Not updated any more | ✅ | ✅ | ✅ |

The gaps on Forge come from Balm, the library this mod needs: it has no Forge version for 26.2, and its Forge version for 26.1 doesn't start.

<a name="installation"></a>
<img src="branding/headers/installation.gif" alt="Installation" width="100%">

1. Install [Fabric](https://fabricmc.net/use/), [Forge](https://files.minecraftforge.net/) or [NeoForge](https://neoforged.net/) for one of the [versions above](#versions).
2. Download Wand of Variance from [CurseForge](https://www.curseforge.com/minecraft/mc-mods/wand-of-variance).
3. Download [**Balm**](https://www.curseforge.com/minecraft/mc-mods/balm) and, on Fabric, [**Fabric API**](https://www.curseforge.com/minecraft/mc-mods/fabric-api).
4. Put everything in your `mods` folder.

Playing multiplayer? Install it on the server and on every client.

<a name="configuration"></a>
<img src="branding/headers/configuration.gif" alt="Configuration" width="100%">

The config file is created the first time you start the game, at `config/wandofvariance-common.toml` (on NeoForge for 26.3 and newer: `config/wandofvariance-local.toml`). In multiplayer, the server's values count.

| Option | Default | What it does |
| --- | --- | --- |
| `wandRange` | `100` | How far away you can aim, in blocks. |
| `wandRadius` | `5` | How many blocks the area reaches from the block you aim at, in every direction. `5` is a cube of 11 × 11 × 11, `0` is a single block. |

A radius of 20 is already almost 69,000 blocks per cast, so go easy on big numbers.

<a name="compatibility"></a>
<img src="branding/headers/compatibility.gif" alt="Compatibility" width="100%">

- **Blocks from other mods** work, both as the block to replace and in the mix.
- **Blocks with a direction or shape:** stairs, slabs, logs, walls and the like keep the direction and shape of the block they replace, as long as the new block has it too. That also works between different kinds of blocks, like from barrels to furnaces, and upside-down stairs and upper slabs stay in the upper half when you replace one with the other. Replacing a double slab with other slabs costs two and gives two back. Torches, signs, banners and heads that hang on a wall stay there when you replace them with others.
- **Redstone:** lamps, trapdoors, fence gates, repeaters and comparators turn on when the wand places them next to power, like when you place them by hand.
- **Blocks the wand leaves alone:** doors, beds, tall plants, and blocks that hold something, like a filled chest, a furnace with fuel or experience, a cauldron with water or a sign with text. That way nothing gets lost. Empty ones are replaced.
- **Protected areas:** the wand follows adventure mode, spawn protection, the world border, and mods that protect claims and colonies, like MineColonies, Flan and Open Parties and Claims. When one of them refuses a block, the wand leaves the rest of that chunk alone too.

Found a mod that doesn't get along? Please [open an issue](https://github.com/ISenseHostility/WandOfVariance/issues).

<a name="faq"></a>
<img src="branding/headers/faq.gif" alt="FAQ" width="100%">

**It says "No replaceable blocks targeted". Why?**<br>
None of the blocks around the spot you aim at is the one in the wand's first slot, or they're all blocks the wand leaves alone, like doors and filled chests. Sneak + right-click to check it. Similar blocks, like Stone and Smooth Stone, are different blocks to the wand.

**It says "The mix doesn't fit here". Why?**<br>
None of the blocks in your mix can stay where they would go, like a torch in the air, or they're doors, beds or tall plants, which the wand doesn't place.

**It says "Not enough ... left" and stopped halfway. Why?**<br>
In survival, the wand stops as soon as it picks a block that isn't in your inventory or your other hand. Get more of the block it names and cast again: the blocks that are already mixed stay as they are.

**It says "No empty buckets left". Why?**<br>
You're replacing powder snow, and it only comes along in a bucket. Put one empty bucket in your inventory for every block of powder snow. When powder snow is in your mix, you get the empty buckets back.

**It says "You can't build here" or "Some blocks here are protected". Why?**<br>
Those blocks are in a claim, a colony or another place where you can't build. Ask the owner for permission to break and place blocks there.

**Can I undo a cast?**<br>
No, so try a new mix on a small piece first. You can always set the wand to replace a block from your mix.

**Can I make some blocks rarer?**<br>
Yes. Every filled slot has the same chance, so three slots of Stone Bricks and one of Mossy Stone Bricks makes one in four mossy.

**Does it need to be on the server?**<br>
Yes. In multiplayer, install it on the server and on every client.

<a name="building-from-source"></a>
<img src="branding/headers/building.gif" alt="Building from source" width="100%">

Gradle has to run on Java 25. It downloads the older Java versions it needs by itself.

```bash
git clone https://github.com/ISenseHostility/WandOfVariance.git
cd WandOfVariance
./gradlew build -Pmc=26.4
```

`-Pmc` picks the Minecraft target: `1.20.1`, `1.21.1`, `26.1` (one jar per loader for 26.1, 26.1.1 and 26.1.2), `26.2`, `26.3` or `26.4` (also for 26.4.1). The jars end up in `fabric/build/libs`, `forge/build/libs` and `neoforge/build/libs`. `./build-all.sh` builds every target and collects the jars in `build/release`.

To try it in a development client, use `./gradlew :fabric:runClient -Pmc=26.4`, or `:forge:` or `:neoforge:` (and `runServer` for a server). Set `CI=true` to skip decompiling Minecraft for NeoForge, which needs a lot of memory.

**One branch for every version:** where Minecraft changed something the mod uses, a project has folders like `src/before_26.1`, `src/from_26.1` or `src/from_1.21_before_26.1` next to `src/main`. The build adds the ones that match the target.

| Path | What's in it |
| --- | --- |
| [`common/`](common) | The mod itself, written against vanilla and Balm |
| [`fabric/`](fabric), [`forge/`](forge), [`neoforge/`](neoforge) | Entry points and metadata for each loader. Forge 26.3 and newer also has a small workaround for a crash in Balm |
| [`versions/`](versions) | One file per Minecraft target, with its loader, Balm and Java versions |
| [`buildSrc/`](buildSrc) | The Gradle setup the projects share |
| [`test/`](test) | Tests the mod on real servers |
| [`branding/`](branding) | Banner, icon, headers and badges, drawn in code |
| [`curseforge.html`](curseforge.html) | The description on CurseForge |

**Testing:** `python3 test/servertest.py --accept-eula` starts a real server for every version and loader, uses the wand on it and checks what happens. It takes about 10 minutes, or longer the first time. `--mc 26.4 --loader fabric` tests only that part, and `--client` also opens the game and takes screenshots. Everything it needs is listed at the top of [`test/servertest.py`](test/servertest.py).

**Releasing:** raise `mod_revision` in `gradle.properties`, update `CHANGELOG.md`, and run the [`publish-curseforge`](.github/workflows/publish-curseforge.yml) workflow from the Actions tab. It uploads every jar with the API token in the repository secret `CURSEFORGE_TOKEN`, which you can create on [CurseForge](https://www.curseforge.com/account/api-tokens). Tick "Dry run" to try it without uploading.

<a name="support"></a>
<img src="branding/headers/support.gif" alt="Support" width="100%">

Bugs, crashes and ideas go to the [issue tracker](https://github.com/ISenseHostility/WandOfVariance/issues). Please include your Minecraft version, mod loader and a log if something crashed.

Wand of Variance is © 2025 ISenseHostility and released under the [MIT License](LICENSE).

<img src="branding/footer.gif" alt="Happy building" width="100%">
