# Design notes

Why things are the way they are. The numbers are defaults and can be changed in the config.

## Aim

The tension of Project Zomboid: slow enemies that become dangerous through numbers, noise and mistakes. Hard, but readable. Every death should have a reason the player can name afterwards.

## Rules

1. **No other mod is needed.** Another mod may do a job better. Then this one steps back.
2. **The game says little.** Nobody is told about an infection. Symptoms, sounds and small icons show it.
3. **Every big attack has a warning** long enough to react to.
4. **Numbers are in the config**, not in the code, when somebody could want to change them.
5. **The server decides.** The client gets one small message, and only when something changed.

## One pass per second

`SurvivorTicker` calls every system for a player once a second, in a fixed order: count, panic, endurance, climate, infection, horde, message. One search for nearby mobs serves panic and infection. Systems do not listen to the player tick on their own.

## Infection

- A hit is a scratch, a laceration or a bite. Armor over the hit part can stop it. Scratches are common and rarely infect, bites are rare and always do.
- The first fifth of the time is silent. Then the cough gives the player away. About a third of the time is left when it becomes severe, which is meant for a trip to find a cure.
- The mod has no cure of its own. Where it comes from is a decision of the modpack.
- With Vulnus, that mod makes the wounds and reports them. Only the chances of infection are taken from here. With Triage the wounds land on its body parts. With both installed Triage is ignored.

## Infected and hordes

- 75% more health and a quarter less speed. One in twenty is a runner, decided once and saved.
- The number around a player is what costs the server most. So the limit is counted every five seconds and each spawn in between is added.
- Special infected take the place of a zombie. They change the danger, not the number.
- A natural spawn over the cap is refused before the game builds the mob. A stand-in goes through the remaining steps, because a refused mob still uses up a place in its pack and in the game's own mob cap of that tick. Skipping those would bring more skeletons and creepers. `tools/game/spawn_rounds.js` compares this with the old way in one game.
- A horde comes on dark, free ground 40 to 56 blocks away and marches. Lit ground stays safe, and so does a player deep underground.
- Baby zombies are off because they are fast and hard to hit, which works against slow enemies.

## Body temperature

- The place gives degrees, clothing changes how they feel, and the body follows slowly. A short trip is safe.
- Warmth never overheats anybody, and a fire never makes a place hotter than comfortable.
- Winter clothing holds a whole snowy night, but only while dry. Soaked, it needs a fire.
- Heat clothing makes a desert comfortable. In the Nether it only wins time.
- `ClimateMath` and `HeatEffects` are free of Minecraft, so the offline test runs the code of the game.
- When Vulnus makes ill from cold or heat, the effects of this mod rest for that side.

## Settings

- The screen in the Mods menu is NeoForge's own. It edits the two files and nothing else.
- NeoForge names a setting after the last word of its path. Several are called `enabled`, so `SettingsBuilder` gives each the whole path as its key.
- There is no single switch for difficulty. It would have to overwrite or silently scale the numbers beside it, and nobody could tell from the file what the game does.

## Optional mods

A class that names another mod is a bridge in `compat`, called only behind the flags in `Compat`. Java loads classes on first use, so a missing mod is never noticed. `check.py` fails when any other class names one.

## Glowing eyes

Entity Texture Features draws a whole model a second time with a texture that is mostly empty. `client/GlowingParts` leaves out the boxes of that second drawing on which every pixel is fully transparent, so the picture stays the same.

- It looks only at boxes built by Entity Model Features and at plain texture files. Animated, blurred or generated textures, other boxes and anything unexpected are drawn as before.
- A box is asked once per glow texture which pixels it shows, with one pixel to spare on every side. The answers are forgotten on a resource reload.
- `compat/GlowPlugin` compares the code of both mods with what the two mixins expect. If an update changes it, or Iris is installed, neither mixin is applied. A changed version is named in the log.
- `fastGlow` in the client file switches it off while the game runs.
