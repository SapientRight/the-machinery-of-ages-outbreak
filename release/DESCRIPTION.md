# The Machinery of Ages: Outbreak

**One bite is enough. You just won't be told.**

Outbreak turns ordinary zombies into a slow, stubborn threat and makes every hit matter. It changes what a zombie can do to you, how the infected behave and how much you can take, and it adds four creatures you will not forget.

It is inspired by **Project Zomboid** and was made for the modpack The Machinery of Ages. It needs no other mods.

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
