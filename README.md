# The Machinery of Ages: Outbreak

![Infected in a street at dusk](release/gallery/01_street_at_dusk.png)

**One bite is enough. You just won't be told.**

Outbreak turns ordinary zombies into a slow, stubborn threat and makes every hit matter. It changes what a zombie can do to you, how the infected behave and how much you can take, and it adds four creatures you will not forget.

It is inspired by **Project Zomboid** and was made for the modpack The Machinery of Ages. It needs no other mods.

> Version 1.8.2, beta. Tested in single player, not on a dedicated server.

![The four special infected](release/gallery/05_the_four.png)

## Infection

- Your health works as in vanilla. What changes is the risk: every hit from an infected counts as a **scratch, a laceration or a bite**.
- **Armor can stop the wound**, and with it the infection. Better armor stops more.
- Scratches carry a 7% chance of infection, lacerations 25%, bites 100%. With The Machinery of Ages: Vulnus, a deep wound counts as a laceration.
- **The game never tells you that you are infected.** You notice it from the symptoms: weakness, hunger, a deep cough that gives you away, and finally slowness.
- An infection kills after three in-game days. The mod itself has no cure, but a modpack can add one. You rise as a zombie where you died, and your next life starts clean.

## The infected

- Slower than vanilla zombies, but with 75% more health. About one in twenty is a runner.
- They do not burn in daylight, and there are no baby zombies unless you allow them.
- More of them spawn, up to a limit of about 40 around each player, so the numbers stay under control.
- After the first three days, **hordes** of 12 to 20 come looking for you. They do not appear on lit ground, so lighting up your base matters.

## The special infected

Four rare creatures take the place of a zombie now and then, first on the second day and all of them from the sixth. Every big attack has a warning you can react to.

- **Stalker:** crawls through the dark without a sound, keeps its distance while you look at it, and leaps when you do not.
- **Screamer:** weak on its own. Its scream sends everything nearby after you and calls a few more. Kill it while it draws breath.
- **Bloater:** bursts into a toxic cloud that can also infect you. Finish it from a distance.
- **Brute:** 120 health, a ground slam and a charge. Step aside and it may run into a wall.

## Body temperature

Snow, rain, cold water and winter nights cool you down. Deserts, the Nether and heavy armor heat you up. It takes minutes, so short trips are safe. Leather clothing, a fire, a roof and hot soup keep you warm. With The Machinery of Ages: Vulnus 0.4.0 or newer, winter clothing gets you through a snowy night as long as it stays dry, and heat clothing helps in the desert and wins time in the Nether. A small icon appears when you are no longer comfortable. There is no thirst.

## You

- **Panic** rises when several infected are in sight and weakens your melee attacks.
- **Endurance** drains while you sprint and fight. Run out and you become slow and weak until you rest.
- Small icons at the edge of the screen show panic, exhaustion, sickness, cold and heat.

## Atmosphere

Thicker fog at night, a heartbeat when you panic, and now and then a sound in the dark behind you.

## Requirements

Minecraft 1.21.1 with NeoForge 21.1.248 or newer. Nothing else is required.

## Works well with

- **The Machinery of Ages: Vulnus 0.3.3 or newer:** wounds, treatment and illness on thirteen body parts. Hits from the infected then leave real wounds, and both mods share one body temperature. Use Vulnus or Triage, not both.
- **Triage (Health System) 2.5.x:** if it is installed, the wounds become real ones. They land on its seven body parts, lacerations and bites bleed, and you treat them with its bandages. Set `heatStress` to `false` in the `[diseases]` section of `triage-server.toml`, or both mods will punish the same heat. Other versions of Triage are not supported, and the game will not start with them.
- **Serene Seasons 10.1:** winter gets colder and summer warmer.
- **Blue's Better Zombies**, a resource pack that needs Entity Model Features and Entity Texture Features. Outbreak does not change how zombies look. This is the pack used in The Machinery of Ages.

## Settings

Open the Mods menu, choose Outbreak and press Config. Every setting is explained there in English, Turkish and Russian. The same settings are in `config/tmoa_outbreak-common.toml` and `config/tmoa_outbreak-client.toml`: infection chances, time until death, zombie health and speed, the day, chance and limits of each special infected, body temperature, horde size and timing, endurance, baby zombies, fog, sounds and icons.

Two options hide messages for players who want a clean screen. Both are off by default:

- `quietChat` leaves only messages from players in the chat.
- `quietActionBar` hides the messages of Outbreak and Triage above the hotbar.

If Triage is installed, Outbreak also stops it from blacking out the whole screen when you faint. Set `clearSight` to `false` to bring that back.

## For modpack makers

- Item tag `tmoa_outbreak:cures`: food or drinks that end the infection and protect for one day. Empty by default.
- Item tags `warm_clothing`, `winter_clothing`, `heat_clothing`, `warming_food` and `cooling_food`, and block tag `heat_sources`: what helps against cold and heat.
- Entity tag `tmoa_outbreak:carriers`: which mobs carry the infection. By default zombies, husks, drowned, zombie villagers and the special infected.
- Structure tag `tmoa_outbreak:infested`: structures where more infected may spawn. Empty by default.
- Optional file `data/tmoa_outbreak/scarcity.json`: rules that make structure loot scarcer. Without it, loot is not changed.

## Commands (operators only)

| Command | What it does |
|---|---|
| `/outbreak status` | Shows infection, panic and endurance |
| `/outbreak infect [ticks]` | Infects you, optionally at a later stage |
| `/outbreak cure` | Removes the infection |
| `/outbreak horde` | Sends a horde now |
| `/outbreak climate [heat]` | Shows or sets body temperature |

## Good to know

- This is a hard mod. Make a backup before adding it to a world you care about.
- It has been tested in single player. It has not been tested on a dedicated server or with several players yet.

## AI assistance

This mod was made with the help of AI. The code and these texts were created with AI assistants (mainly Claude by Anthropic), directed and reviewed by the author. The screenshots were taken in the game on a street built for the pictures, not generated. They show the zombies of the resource pack Blue's Better Zombies, which is not included.

## Install

1. Install NeoForge for Minecraft 1.21.1.
2. Put the jar into the folder `mods`.
3. On a server, install the mod on both sides.

The changes of every version are in [release/CHANGELOG.md](release/CHANGELOG.md).

## For developers

The project has no Gradle files. The build scripts use Python 3, JDK 21 and a NeoForge installed by the CurseForge app, and download nothing. They expect this repository in a folder `tmoa-mods/outbreak`, and the commands below are run from the folder above `tmoa-mods`. The paths to Java and to the game are at the top of the scripts. Tests that start the game need further folders of my own workspace.

### Build

From the project folder, with JDK 21, Python 3 and the CurseForge launcher's NeoForge 21.1.268 installed. Nothing is downloaded.

```
python -B tmoa-mods/outbreak/build.py <triage jar> --vulnus=<vulnus jar>
python -B tmoa-mods/outbreak/tools/check.py <triage jar> <vulnus jar>
```

The first command writes `build/tmoa_outbreak-<version>.jar`. The other mods are only needed to compile against. The second checks that jar without starting the game. The version is in `src/main/resources/META-INF/neoforge.mods.toml`.

### Layout

| Path | Content |
|---|---|
| `src/main/java/dev/tmoa/outbreak/` | The code, see below |
| `src/main/resources/` | Texts in three languages, sounds, tags, damage types, mixin list |
| `docs/` | [Design notes](docs/DESIGN.md), the [guide for modpack makers](docs/MODPACKS.md) and pictures |
| `release/` | Texts and pictures for the CurseForge page |
| `tools/check.py`, `tools/java/` | Offline checks |
| `tools/mob_textures.py` | Draws the textures of the special infected during the build |
| `tools/settings-1.8.0.json` | Settings of 1.8.0. The check compares against it, so no file of a player breaks |
| `tools/game/` | Prepares small test instances and holds their scripts |

### Packages

| Package | Job |
|---|---|
| (root) | `OutbreakMod`: entry point, shared tags and the saved state of a player |
| `config` | Every setting, one class per topic |
| `infection` | Wounds, chances, the course of the infection, cures, rising after death |
| `horde` | Traits of the ordinary infected, the limit around a player, hordes |
| `mob` | The four special infected and how they appear |
| `climate` | Body temperature |
| `survivor` | State of a player, panic, endurance and the pass that calls every system once a second |
| `loot` | Scarcity rules for loot and structures |
| `compat` | Everything that knows another mod |
| `network`, `command` | The message to the client, `/outbreak` |
| `client` | Settings screen, icons, sounds, fog, quiet chat, models |
| `mixin` | Changes to the game that have no event |

### What has to stay

Worlds, modpacks, Vulnus and the test scripts rely on these names:

- Mod id `tmoa_outbreak`, the ids of entities, items, sounds, damage types and the loot modifier `tmoa_outbreak:scarcity`
- The tags in [docs/MODPACKS.md](docs/MODPACKS.md) and the format of `scarcity.json`
- Names and places in the two config files
- The names in `SurvivorState.CODEC`, and the keys `tmoa_outbreak_wet`, `tmoa_outbreak_fire` and `tmoa_outbreak_runner`
- `dev.tmoa.outbreak.OutbreakMod.SURVIVOR` with the field `bodyHeat` and the method `cure`, for test scripts

## More

Part of the modpack The Machinery of Ages. The other two mods: [Cities](https://github.com/SapientRight/the-machinery-of-ages-cities), [Vulnus](https://github.com/SapientRight/the-machinery-of-ages-vulnus).

## License

All rights reserved, see [LICENSE](LICENSE). Found a bug? Open an issue with your version, the other mods and the log.
