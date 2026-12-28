# Guide for modpack makers

Everything here works with a datapack or KubeJS and the two config files. No code is needed.

## Settings

Mods menu, Outbreak, Config. Or edit the files; every entry has a comment.

| File | Content |
|---|---|
| `config/tmoa_outbreak-common.toml` | Rules. In multiplayer the file of the server counts |
| `config/tmoa_outbreak-client.toml` | What one player sees and hears |

Most changes count at once. The exceptions:

- Health and speed of infected that already exist change when their chunk loads again.
- A runner is chosen once per mob.
- A horde that is already planned keeps its time.

Places to start:

| Wish | Setting |
|---|---|
| Fewer zombies, better performance | `infected.capPerPlayer`, `infected.infestedCapPerPlayer` |
| Longer time to find a cure | `infection.fatalTicks` |
| No infection at all | the three chances under `wounds` and `specials.bloater.burstInfectionChance` at 0 |
| No tiredness | `survivor.endurance = false` |
| Later or rarer special infected | `fromDay` and `chance` under `specials` |
| No body temperature | `climate.enabled = false` |

## Tags

| Tag | Kind | Meaning | Default |
|---|---|---|---|
| `tmoa_outbreak:carriers` | entity type | Carries the infection, counts for the limit, causes panic | Zombie, husk, drowned, zombie villager and the special infected |
| `tmoa_outbreak:infested` | structure | The higher limit applies inside | Empty |
| `tmoa_outbreak:cures` | item | Ends the infection when used up and protects for a day | Empty |
| `tmoa_outbreak:warm_clothing` | item | Light clothing against cold | Leather armor |
| `tmoa_outbreak:winter_clothing` | item | Winter clothing | That of Vulnus |
| `tmoa_outbreak:heat_clothing` | item | Clothing against heat | That of Vulnus |
| `tmoa_outbreak:warming_food`, `cooling_food` | item | Moves the body towards comfortable | See the jar |
| `tmoa_outbreak:held_warmth`, `held_cooling` | item | Helps while held | See the jar |
| `tmoa_outbreak:heat_sources` | block | Warms and dries. A block with the state `lit` or `active` counts only while that is on | See the jar |

A cure as a datapack file, `data/tmoa_outbreak/tags/item/cures.json`:

```json
{"values": ["mypack:antiviral_ampoule"]}
```

## Scarce loot

Without the file `data/tmoa_outbreak/scarcity.json` no loot changes. With it, containers and structures look as if others were there first.

```json
{
  "tables": ["minecraft:chests/.*"],
  "except_tables": ["minecraft:chests/spawn_bonus_chest"],
  "items": [
    {"enchanted": true, "keep": 0.1},
    {"items": "minecraft:diamond.*", "keep": 0.05, "max": 1},
    {"items": "minecraft:.*_ingot", "keep": 0.3, "max": 2}
  ],
  "blocks": {"minecraft:diamond_block": "minecraft:stone"}
}
```

| Entry | Meaning |
|---|---|
| `tables` | Loot tables the rules apply to |
| `except_tables` | Tables left alone after all. Optional |
| `items` | Rules in order. The first that matches decides, and an item without a rule stays |
| `items`, inside a rule | Which items. Leave it out for all |
| `enchanted` | `true`: only enchanted items and books |
| `keep` | Chance that a stack is still there, 0 to 1 |
| `max` | A larger stack shrinks to a random size up to this |
| `blocks` | Valuable blocks in generated structures and what stands there instead. Optional |

Tables and items are regular expressions that have to match the whole id. Items saved inside structure files follow the same item rules, whatever the table. Blocks and saved items change only in chunks that generate afterwards. `/reload` reads the file again; the log then says how many rules it found, or what is wrong with it.

## Commands

For operators: `/outbreak status`, `infect [ticks]`, `cure`, `horde`, `climate [heat from -1 to 1]`.
