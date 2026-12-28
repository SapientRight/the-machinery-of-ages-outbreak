# 1.8.2

- Better server speed at night: a mob that the infected cap would refuse is no longer built first. As many infected spawn as before
- Better FPS near many infected: parts of a model without glowing pixels are no longer drawn a second time. The eyes look the same
- New client setting `fastGlow`: off brings back the old way of drawing glowing eyes
- Existing worlds and config files keep working

# 1.8.1

- A settings screen: open the Mods menu, choose Outbreak and press Config. Every setting has a name and an explanation in English, Turkish and Russian
- Every entry in the two config files now has a comment with its unit
- New setting `endurance` under `[survivor]`: off means that nobody tires
- New setting `babies` under `[infected]`: allows baby zombies
- The defaults play exactly as 1.8.0. Existing worlds and config files keep working

# 1.8.0

- Winter clothing: the new item tag `winter_clothing` keeps you twice as warm as leather. Soaked it loses 80% of its warmth, and in cold air it hardly dries without a fire
- Heat clothing: the new item tag `heat_clothing` weighs nothing in the heat and keeps you comfortable in a desert. In the Nether you still heat up just as far, but a full set makes it take 3.5 times as long
- Every piece counts by how much of the body it covers, so mixed clothing works
- Both tags hold the winter and heat clothing of The Machinery of Ages: Vulnus 0.4.0 when it is installed, and are empty otherwise. Without such clothing nothing changes
- New settings under `[climate]`: `winterClothingWarmth`, `winterClothingSoakedLoss`, `winterClothingDryTime`, `heatClothingCooling`, `heatClothingNetherSlowdown`
- `/outbreak climate` also shows how much winter and heat clothing you wear

# 1.7.4

- With Vulnus, a deep wound from the infected now infects as often as a laceration, by default 25%. Both use `lacerationInfectionChance`

# 1.7.3

- Needs Vulnus 0.3.3 or newer when Vulnus is installed. The virus then shows an icon in the row of Vulnus at the top right, from the stage with the cough on. The first stages stay hidden

# 1.7.2

- Needs Vulnus 0.3.1 or newer when Vulnus is installed. A cold can cough there too, so the cough of a cold now waits after a cough of the virus
- The line of the virus says that the cough is deep, so the two can be told apart. It shows even while `quietActionBar` hides the other lines

# 1.7.1

- Needs Vulnus 0.3.0 or newer when Vulnus is installed. It now makes ill from cold and heat, so damage, slowness, weakness, hunger, breath sounds and the two temperature icons of this mod rest meanwhile
- An illness switched off in the config of Vulnus brings the effects of this mod back for that side
- Vulnus also learns how wet you are

# 1.7.0

- Optional support for The Machinery of Ages: Vulnus 0.1.1 or newer. It makes the wounds and asks the armor; scratches, lacerations and bites from the infected still infect with the same chances
- With Vulnus, body temperature is shared with it. Severe cold then slows and weakens through frostbite, no longer through this mod as well. Its heat packs and cooling cloths change the temperature of the body
- Turkish and Russian
- Nothing changes without Vulnus

# 1.6.0

- Four special infected: stalker, screamer, bloater and brute
- Body temperature: cold and heat from biome, weather, time of day, water, height, clothing and fires
- Modpacks can add a cure with the item tag `tmoa_outbreak:cures`, which also protects for a day
- Optional support for Serene Seasons
- With Triage, set `heatStress` to `false` in its config, or both mods will punish the same heat
- Not yet tested on a dedicated server

# 1.5.1

First public release for Minecraft 1.21.1 and NeoForge. No other mods required.

- Hits from the infected can infect you, and armor can stop them
- Vanilla health on its own; with Triage 2.5.x, hits also leave wounds that bleed on its body parts
- A hidden infection with growing symptoms, fatal after three in-game days
- Slow, tough infected that survive daylight, with a few runners
- Hordes after the first three days
- Panic and endurance, shown by small icons
- Night fog, heartbeat and distant sounds
- Settings for nearly all of it, and tags for modpack makers
- Not yet tested on a dedicated server
