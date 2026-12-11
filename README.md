# GachaCrate

**Gacha crates for Minecraft servers** with real pity, rate-up rewards, 10-pulls, holograms that show each player their own pity, an in-game editor and five wish animations. No resource pack needed.

Spigot / Paper **1.20.4 – 1.21.x** · Java 17+ · Free

---

**Download:** [latest release](https://github.com/Kazumiii-arch/GachaCrate/releases/latest) · [Voltz Studio store](https://www.voltzstudio.online/product.html?id=gachacrate)

## Features

- **Real gacha odds.** 0.6% 5★ base rate, soft pity from pull 74, guaranteed 5★ by pull 90, a 4★ at least every 10 pulls, 50/50 rate-up with a guarantee after losing. Every number can be changed per banner.
- **Banners.** Limited or standard, with start and end dates, rate-up 5★ and 4★ rewards, and shared pity between limited banners.
- **Placeable crates.** Turn any block into a crate. Right-click to wish, left-click to preview, sneak + right-click for a quick single wish. Crates are protected from breaking, explosions and pistons.
- **Holograms.** The built-in hologram shows the banner, time left, the rate-up reward spinning above the crate, and a line only *you* see with *your* pity. DecentHolograms, FancyHolograms and other hologram plugins are supported too.
- **Five wish animations, chosen per banner:**
  - *Altar*: a ring of light forms, orbs fly out of the crate and burst into the rewards.
  - *Starfall*: shooting stars fall onto the crate, then open one by one.
  - *Vortex*: orbs whirl around the crate, then fan out and burst.
  - *Roulette*: the classic crate spinner.
  - *Instant*: straight to the results.

  The rarest result is revealed last, other players can watch, and anyone can sneak to skip.
- **Crate particles.** Nine styles (halo, helix, orbit, beacon, sparkle, runes, flames, aurora and galaxy) in eight colors, chosen per banner.
- **In-game editor** (`/gacha admin`). Create banners, add the item in your hand as a reward, set stars, names, commands, odds, dates, animations and particles.
- **Gems.** Starting gems, daily free gems, and a gem shop with money from Vault.
- **History and logs.** Each player's last 100 pulls in a menu, plus a monthly log file of every pull for support.
- **Safe.** Rewards are given the moment you pull, so logging out or skipping never loses anything. Saves can't overwrite newer data, and data files are backed up automatically.
- **PlaceholderAPI** placeholders for scoreboards and holograms.
- **Translatable.** Everything players see is in `messages.yml`.

---

## Quick start

1. Drop `GachaCrate.jar` in `plugins/` and restart. Two starter banners (Dawnfire and Starlight) with 25 rewards are created for you.
2. Look at a block and run `/gacha admin place dawnfire`.
3. Right-click the crate. New players start with 1,600 gems, enough for one 10-pull.
4. Run `/gacha admin` to open the editor and make your own banners.

---

## Commands

| Command | What it does |
|---|---|
| `/gacha` | Open the wish menu |
| `/gacha banners` | Banners running now |
| `/gacha pull <banner> [1\|10]` | Pull from chat |
| `/gacha rates <banner>` | Odds, pity rules and rewards |
| `/gacha pity` | Your pity on every banner |
| `/gacha history [page]` | Your last pulls |
| `/gacha gems` | Your gems |
| `/gacha daily` | Claim free daily gems |
| `/gacha shop` | Buy gems with money (needs Vault) |
| `/gacha admin` | **Open the editor** |
| `/gacha admin place <banner>` | Turn the block you look at into a crate |
| `/gacha admin remove` | Remove the crate you look at (or sneak + break it) |
| `/gacha admin crates` | List placed crates |
| `/gacha admin gems <give\|take\|set> <player> <amount>` | Change gems (works offline) |
| `/gacha admin resetpity <player> [group]` | Reset pity |
| `/gacha admin simulate <banner> [pulls]` | Test the odds without giving anything |
| `/gacha admin backup [list\|restore <name>]` | Back up the data files, list backups or restore one |
| `/gacha admin reload` | Reload config and files |

Aliases: `/wish`, `/gc`, `/crates`.

## Permissions

| Permission | Default | |
|---|---|---|
| `gacha.user` | everyone | All player features |
| `gacha.pull` | everyone | Pull on banners |
| `gacha.pull.<banner>` | not set | Set to **false** to lock one banner |
| `gacha.admin` | op | All admin features |
| `gacha.admin.edit` | op | Editor, crates, gems, pity, reload |
| `gacha.admin.view` | op | See other players' gems, pity and history |

## Placeholders (PlaceholderAPI)

| Placeholder | Value |
|---|---|
| `%gacha_gems%` / `%gacha_gems_formatted%` | Gems (`1600` / `1,600`) |
| `%gacha_pulls%` | Total pulls |
| `%gacha_5stars%`, `%gacha_4stars%` | 5★ and 4★ pulled |
| `%gacha_pity_<banner>%` | Pulls since the last 5★ |
| `%gacha_left_<banner>%` | Pulls until the 5★ is guaranteed |
| `%gacha_pity4_<banner>%`, `%gacha_left4_<banner>%` | The same for 4★ |
| `%gacha_guaranteed_<banner>%` | `yes` if the next 5★ is the rate-up |
| `%gacha_banner_<banner>_name%` | Banner name |
| `%gacha_banner_<banner>_ends%` | Time left (`3d 4h`) |
| `%gacha_banner_<banner>_cost%` | Gems per pull |

## Holograms

Set `crates.hologram.provider` in `config.yml`:

- **`auto`** (default) uses FancyHolograms or DecentHolograms when one is installed, and otherwise the built-in hologram.
- **`builtin`** needs no plugin, and each player sees their own pity line.
- **`decentholograms`** or **`fancyholograms`** use that plugin. Per-player pity works through the PlaceholderAPI placeholders in `external-lines`.
- **`commands`** works with any other hologram plugin. Fill in its create, add-line and delete commands.

## Files

| File | |
|---|---|
| `config.yml` | Gems, shop, animations, crates, holograms |
| `messages.yml` | Everything players see (translate it here) |
| `banners.yml` | Banners: odds, rewards, dates, animation, particles |
| `rewards.yml` | Every reward |
| `placed-crates.yml` | Crate locations |
| `profiles/<uuid>.yml` | Each player's gems, pity and history |
| `logs/pulls-<month>.log` | Every pull |
| `backups/` | Automatic backups |

## How the odds work

Each pull rolls for a 5★ at the base rate. From the soft-pity pull, the chance rises by the soft-pity step each pull, and the hard-pity pull is always a 5★. When a 5★ is pulled, a 50/50 decides whether it's the rate-up reward. After losing, the next 5★ is guaranteed to be the rate-up. 4★s work the same way with their own guarantee.

With the defaults, players get a 5★ every **~62 pulls** on average (a 1.6% overall rate), and **2 in 3** of them are the rate-up. Use `/gacha admin simulate <banner>` to test your own numbers.

## Usage stats

GachaCrate sends anonymous usage stats every 2 hours so the developer can see how many servers use it:
a random server ID, the server type and version (e.g. Paper 1.21.4), the online player count and the
plugin version. Nothing about players, worlds or your server's address. Turn it off with `stats: false`
in `config.yml`.

## Building

```
gradle build
```

The jar is written to `build/libs/`. Every push is built and tested by GitHub Actions.

## Support

Report bugs and request features in the [GitHub issues](https://github.com/Kazumiii-arch/GachaCrate/issues).

## License

GachaCrate is free software under the [GNU GPL v3](LICENSE). You may use it on any server, read the code and
change it. If you share a changed version, it must stay open source under the same license and keep the credit
to Voltz Studio. Selling closed-source copies is not allowed.
