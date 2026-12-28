// Test copy only. Runs every ability of the special infected against a real survival player and reports lines starting with MOBS.
const EntityType = Java.loadClass('net.minecraft.world.entity.EntityType')
const SpawnType = Java.loadClass('net.minecraft.world.entity.MobSpawnType')
const Mod = Java.loadClass('dev.tmoa.outbreak.OutbreakMod')
const Config = Java.loadClass('dev.tmoa.outbreak.config.InfectedSettings')
const Special = Java.loadClass('dev.tmoa.outbreak.mob.SpecialInfected')
const KINDS = ['brute', 'screamer', 'stalker', 'bloater']
const OY = 64
const Body = Platform.isLoaded('triage') ? Java.loadClass('com.claudemods.triage.body.Body') : null
let reported = false, clock = 0, step = -1, left = 0, watch = null, note = {}, deaths = []
let S, P, L

function run(c) { return S.runCommandSilent(c) }
function say(name, value) { console.info('MOBS ' + name + ' ' + (typeof value == 'string' ? value : JSON.stringify(value))) }
function all(type) { let out = [];
  L.getEntities().forEach(e => { if (!e.player && (!type || String(e.type) == type)) out.push(e) }); return out }
function mob(kind) { return all('tmoa_outbreak:' + kind)[0] }
function state() { return P.getData(Mod.SURVIVOR.get()) }
function clear() { all().forEach(e => e.discard()) }
function fresh(yaw) {
  clear(); run('effect clear @p'); run('fill -20 64 -20 20 70 20 air'); run(`tp @p 0.5 64 0.5 ${yaw || 0} 0`);
    run('execute as @p run outbreak cure'); state().immuneTicks = 0
  // Triage keeps wounds of its own, which plain healing does not touch.
  if (Body) { let body = Body.of(P); body.resetAll(); body.clearDowned(); body.clearFaint(0); Body.sync(P) }
  P.setHealth(20); P.foodData.setFoodLevel(20); note = {acts: '', low: 20, far: 0, jump: 0}
}
function iron() { ['head helmet', 'chest chestplate', 'legs leggings',
  'feet boots'].forEach(x => { let [slot, item] = x.split(' '); run(`item replace entity @p armor.${slot} with iron_${item}`) }) }
function put(kind, x, z, nbt) { run(`summon tmoa_outbreak:${kind} ${x} 64 ${z} {PersistenceRequired:1b${nbt ? ',' + nbt : ''}}`) }
/** Remembers the actions of a mob, the worst health of the player and how far it was thrown. */
function follow(kind, extra) {
  return () => {
    let m = mob(kind)
    if (Body && (Body.of(P).downed() || Body.of(P).fainted())) note.downed = true
    if (m) { let a = String(m.action()); if (note.acts.slice(-1) != a) note.acts += a }
    note.low = Math.min(note.low, P.health); note.far = Math.max(note.far, Math.sqrt(P.x * P.x + P.z * P.z));
      note.jump = Math.max(note.jump, P.y - OY)
    if (extra) extra(m)
  }
}
function result() { return {actions: note.acts, playerLow: Math.round(note.low * 10) / 10,
  thrown: Math.round(note.far * 10) / 10, up: Math.round(note.jump * 100) / 100} }
/** Only the ones a scream brought; night adds others while spawning is on. */
function called() { return all('minecraft:zombie').filter(z => String(z.getSpawnType()) == 'REINFORCEMENT').length }
function zombies() { return all('minecraft:zombie').length }

EntityEvents.death(event => {
  if (event.entity.player) return
  let by = event.source.actual
  deaths.push(String(event.entity.type).replace('tmoa_outbreak:', '') + ' by ' + (by ? String(by.type) : 'nobody'))
})

let sample = (count, type) => {
  let seen = {brute: 0, screamer: 0, stalker: 0, bloater: 0}
  for (let i = 0; i < count; i++) {
    state().infectedNearby = 0
    EntityType.ZOMBIE.spawn(L, new BlockPos(6, 64, 6), type)
    let made = L.getEntitiesOfClass(Special, P.getBoundingBox().inflate(40))
    made.forEach(e => { seen[String(e.type).split(':')[1]]++ })
    all().forEach(e => e.discard())
  }
  return seen
}

/** [ticks to wait after it, what to do, what to do every tick meanwhile, what to report at the end] */
const STEPS = [
  [40, () => { ['gamerule doMobSpawning false', 'gamerule doDaylightCycle false', 'gamerule doImmediateRespawn true',
    'gamerule naturalRegeneration false', 'weather clear', 'difficulty hard',
    'time set 18000', 'gamemode survival @a', 'forceload add -48 -48 48 48', 'spawnpoint @p 0 64 0'].forEach(run) }],
  [10, () => { fresh(); KINDS.forEach((k, i) => put(k, 14 + i * 3, 14, 'NoAI:1b')) }, null, () => {
    KINDS.forEach(k => { let m = mob(k);
      say('HEALTH ' + k, {max: m.getMaxHealth(), now: m.getHealth(), speed: Math.round(m.getSpeed() * 1000) / 1000,
      undead: m.isInvertedHealAndHarm()}) })
  }],
  [110, () => {}, null, () => say('CAP counts all four', state().infectedNearby)],
  // Brute
  [70, () => { fresh(); put('brute', 0.5, 2.7, 'Cooldown:2000') }, follow('brute'), () => say('BRUTE blow', result())],
  [70, () => { fresh(); put('brute', 0.5, 3.5) }, follow('brute'), () => say('BRUTE slam, player stands still', result())],
  [70, () => { fresh(); put('brute', 0.5, 3.5) }, follow('brute',
    m => { if (m && m.action() == 2 && m.actionTicks() == 20) run('tp @p 0.5 64 -3') }),
      () => say('BRUTE slam, player steps back in the wind-up', result())],
  [130, () => { fresh(); put('brute', 0.5, 10.5) }, follow('brute'), () => say('BRUTE charge, player stands still', result())],
  [150, () => { fresh(); run('fill -4 64 -3 4 67 -3 stone'); put('brute', 0.5, 9.5) },
    follow('brute', m => { if (m && m.action() == 3 && m.actionTicks() == 24) run('tp @p 5.5 64 1.5') }),
    () => say('BRUTE charge, player steps aside, wall behind', result())],
  // The same three hits in full iron.
  [70, () => { fresh(); iron(); put('brute', 0.5, 2.7, 'Cooldown:2000') }, follow('brute'),
    () => { say('IRON blow', result()); run('clear @p') }],
  [70, () => { fresh(); iron(); put('brute', 0.5, 3.5) }, follow('brute'), () => { say('IRON slam', result()); run('clear @p') }],
  [75, () => { fresh(); iron(); put('brute', 0.5, 10.5) }, follow('brute'), () => { say('IRON charge', result()); run('clear @p') }],
  // Screamer
  [140, () => { fresh();
    for (let i = 0; i < 6; i++) run(`summon zombie ${20 + i} 64 30 {PersistenceRequired:1b,Tags:["idle"]}`); put('screamer', 0.5, 9.5);
      note.before = 6; note.hunting = 0 },
    follow('screamer', m => {
      if (!m) return
      if (m.action() == 1 && m.actionTicks() == 30) {
        note.targetsBefore = all('minecraft:zombie').filter(z => z.getTarget() != null).length; run('gamerule doMobSpawning true') }
      if (m.action() == 1 && m.actionTicks() == 40) { run('gamerule doMobSpawning false'); note.called = called();
        note.hunting = all('minecraft:zombie').filter(z => z.getTags().contains('idle') && z.getTarget() != null).length }
    }), () => say('SCREAMER scream', {actions: note.acts, called: note.called, idleHuntingBefore: note.targetsBefore,
      idleHuntingAfter: note.hunting, cooldown: mob('screamer') ? mob('screamer').cooldown() : -1, panic: state().panic})],
  [160, () => { note.acts = '' }, follow('screamer'), () => say('SCREAMER within the cooldown', {actions: note.acts, called: called()})],
  [70, () => { fresh(); put('screamer', 0.5, 9.5) }, follow('screamer'),
    () => say('SCREAMER with doMobSpawning off', {downed: !!note.downed, actions: note.acts, called: called(), zombies: zombies()})],
  [70, () => { fresh(); put('screamer', 0.5, 9.5) }, follow('screamer', m => {
      // Natural spawns share the gamerule and may take a free place earlier in the same tick.
      let natural = all('minecraft:zombie').filter(z => String(z.getSpawnType()) == 'NATURAL').length
      if (m && m.cooldown() > 0 && !note.count) { note.count = state().infectedNearby; note.natural = natural - (note.lastNatural || 0) }
      note.lastNatural = natural
      state().infectedNearby = Config.CAP.get() - 2;
        if (m && m.action() == 1) run('gamerule doMobSpawning ' + (m.actionTicks() > 32 && m.actionTicks() < 39)) }),
    () => { run('gamerule doMobSpawning false');
      say('SCREAMER two below the cap', {countAfter: note.count, naturalInThatTick: note.natural,
        cooldown: mob('screamer') ? mob('screamer').cooldown() : -1, downed: !!note.downed, actions: note.acts, called: called()}) }],
  [70, () => { fresh(); put('screamer', 0.5, 9.5) }, follow('screamer',
    m => { if (m && m.action() == 1 && m.actionTicks() == 20) { run('gamerule doMobSpawning true');
      run('damage @e[type=tmoa_outbreak:screamer,limit=1] 60 player_attack by @p') }
      if (m && m.actionTicks() == 20) note.killed = clock
      if (note.killed && clock == note.killed + 25) run('gamerule doMobSpawning false') }),
    () => { run('gamerule doMobSpawning false');
      say('SCREAMER killed in the wind-up', {downed: !!note.downed, actions: note.acts, called: called(), deaths: deaths}) }],
  // Bloater
  [90, () => { fresh(); deaths = []; put('bloater', 0.5, 2.9);
    run('damage @e[type=tmoa_outbreak:bloater,limit=1] 65 player_attack by @p') },
    follow('bloater', () => { let e = P.getActiveEffects().toString(); if (e.indexOf('poison') >= 0) note.poison = true;
      if (e.indexOf('nausea') >= 0) note.nausea = true;
        note.clouds = Math.max(note.clouds || 0, all('minecraft:area_effect_cloud').length) }),
    () => say('BLOATER hurt by the player, bursts alone', {actions: note.acts, deaths: deaths, poison: !!note.poison,
      nausea: !!note.nausea, clouds: note.clouds, playerLow: note.low, bloatersLeft: all('tmoa_outbreak:bloater').length,
        infected: state().infected()})],
  [80, () => { fresh(); deaths = []; put('bloater', 0.5, 14.5, 'Health:20f') }, follow('bloater'),
    () => say('BLOATER hurt by nobody, player 14 blocks away', {actions: note.acts, deaths: deaths, playerLow: note.low,
      effects: P.getActiveEffects().size(), infected: state().infected()})],
  [5, () => {
    fresh(); let caught = 0, near = 200
    for (let i = 0; i < near; i++) { state().infectedTicks = -1; put('bloater', 0.5, 2.5); mob('bloater').kill();
      if (state().infected()) caught++; clear() }
    let far = 0
    for (let i = 0; i < 60; i++) { state().infectedTicks = -1; put('bloater', 0.5, 7.5); mob('bloater').kill();
      if (state().infected()) far++; clear() }
    say('BLOATER infections', {near: caught + ' of ' + near, sevenBlocksAway: far + ' of 60'})
  }],
  // Kills by the player
  [30, () => { fresh(); deaths = [];
    ['brute', 'screamer', 'stalker', 'bloater'].forEach((k, i) => { put(k, 10 + 3 * i, 12, 'NoAI:1b');
      run(`damage @e[type=tmoa_outbreak:${k},limit=1] 500 player_attack by @p`) }) },
    null, () => say('KILLS by the player', {deaths: deaths,
      drops: all('minecraft:item').map(e => String(e.item.id).replace('minecraft:', '') + 'x' + e.item.count),
        xp: all('minecraft:experience_orb').length})],
  // Stalker
  [700, () => { fresh(180); note.moods = ''; put('stalker', 0.5, 18.5) },
    follow('stalker', m => { if (!m) return; let n = String(m.moodName())[2]; if (note.moods.slice(-1) != n) note.moods += n;
      P.setHealth(20) }),
    () => say('STALKER behind the player (letters: R lurk, T retreat, S rush)',
      {moods: note.moods, actions: note.acts, playerLow: note.low})],
  [120, () => { fresh(0); note.moods = ''; put('stalker', 0.5, 16.5); note.reach = 0 },
    follow('stalker', m => { if (!m) return; let n = String(m.moodName())[2]; if (note.moods.slice(-1) != n) note.moods += n;
      note.reach = Math.max(note.reach, m.distanceTo(P)) }),
    () => say('STALKER stared at from 16 blocks', {moods: note.moods, farthest: Math.round(note.reach * 10) / 10, playerLow: note.low})],
  [100, () => { run('time set 6000'); fresh(180); put('stalker', 0.5, 16.5) }, null,
    () => { let m = mob('stalker'); say('STALKER by day, 16 blocks away', {target: m.getTarget() != null}); run('time set 18000') }],
  // Walking speed in blocks per second, straight at a player 24 blocks away.
  [130, () => { fresh(180); run('gamerule doDaylightCycle false');
    KINDS.forEach((k, i) => put(k, -9 + 6 * i, 24, 'Cooldown:2000')); run('summon zombie 14 64 24');
      all().forEach(e => e.setTarget(P)); note.at = {} },
    () => { note.n = (note.n || 0) + 1;
      if (note.n == 30 || note.n == 110) all().forEach(e => { let k = String(e.type).split(':')[1];
        if (note.n == 30) note.at[k] = [e.x, e.z];
          else if (note.at[k]) note.at[k] = Math.round(Math.sqrt(Math.pow(e.x - note.at[k][0], 2)
            + Math.pow(e.z - note.at[k][1], 2)) / 4 * 100) / 100 }) },
    () => say('WALK blocks per second', note.at)],
  [5, () => {
    let row = {}
    KINDS.forEach(k => {
      fresh(); put(k, 0.5, 5, 'NoAI:1b'); let caught = 0
      for (let i = 0; i < 400; i++) { state().infectedTicks = -1; P.setHealth(20); P.invulnerableTime = 0;
        run('damage @p 1 minecraft:mob_attack by @e[type=tmoa_outbreak:' + k + ',limit=1]'); if (state().infected()) caught++ }
      row[k] = caught
    })
    say('WOUNDS infections in 400 hits without armor', row)
  }],
  [90, () => { fresh(); run('fill -40 20 -3 40 24 3 air'); run('tp @p 0.5 20 0.5 0 0');
    run('summon tmoa_outbreak:screamer 9.5 20 0.5 {PersistenceRequired:1b}') },
    follow('screamer', m => { if (m && m.action() == 1) run('gamerule doMobSpawning ' + (m.actionTicks() > 33 && m.actionTicks() < 38)) }),
    () => { run('gamerule doMobSpawning false');
      say('SCREAMER in a tunnel under ground', {downed: !!note.downed, actions: note.acts, called: called(), depth: P.y});
        run('fill -40 20 -3 40 24 3 stone') }],
  // Spawning. Every sample asks for a zombie and counts what came instead.
  [5, () => { fresh(); run('time set 18000'); say('SPAWN day 0, 1500 natural', sample(1500, SpawnType.NATURAL)) }],
  [5, () => { run('time set 90000'); say('SPAWN day 3, 1500 natural', sample(1500, SpawnType.NATURAL)) }],
  [5, () => { run('time set 258000'); say('SPAWN day 10, 4000 natural', sample(4000, SpawnType.NATURAL)) }],
  [5, () => say('SPAWN day 10, 4000 from spawners', sample(4000, SpawnType.SPAWNER))],
  [5, () => say('SPAWN day 10, 4000 in city streets', sample(4000, SpawnType.EVENT))],
  [5, () => say('SPAWN day 10, 1500 called by a scream', sample(1500, SpawnType.REINFORCEMENT))],
  [5, () => {
    clear(); let most = 0, brutes = 0
    for (let i = 0; i < 9000; i++) { state().infectedNearby = 0;
      EntityType.ZOMBIE.spawn(L, new BlockPos(6 - i % 12, 64, 6), SpawnType.NATURAL); all('minecraft:zombie').forEach(z => z.discard()) }
    most = L.getEntitiesOfClass(Special, P.getBoundingBox().inflate(60)); let row = {}
    most.forEach(e => { let k = String(e.type).split(':')[1]; row[k] = (row[k] || 0) + 1 })
    say('LIMIT near the player after 9000 natural spawns', {total: most.size(), kinds: row}); clear()
  }],
  [5, () => { run('gamerule doMobSpawning true'); let rows = []; for (let i = 0; i < 6; i++) { state().infectedNearby = 0;
    run('execute as @p run outbreak horde'); let s = L.getEntitiesOfClass(Special, P.getBoundingBox().inflate(80)); let k = [];
      s.forEach(e => { k.push(String(e.type).split(':')[1]) }); rows.push(zombies() + ' zombies + ' + (k.join(',') || 'none'));
        clear() } say('HORDE day 10', rows) }],
  [5, () => { run('time set 42000'); let early = all().length; clear(); let count = 0, special = 0;
    for (let i = 0; i < 40; i++) { state().infectedNearby = 0; run('execute as @p run outbreak horde'); count += zombies();
      special += L.getEntitiesOfClass(Special, P.getBoundingBox().inflate(80)).size();
        clear() } run('gamerule doMobSpawning false');
          say('HORDE day 1, 40 hordes', {zombies: count, special: special, naturalBefore: early}) }],
  [20, () => { fresh(); KINDS.forEach((k, i) => put(k, 10 + 3 * i, 12)); run('difficulty peaceful') }, null,
    () => { say('PEACEFUL left', all().length); run('difficulty hard') }],
  // For the second start of the same world.
  [10, () => { fresh(); KINDS.forEach((k, i) => put(k, 10 + 3 * i, 12, `NoAI:1b,Health:41f,Cooldown:777,Tags:["saved"]`));
    run('damage @e[type=tmoa_outbreak:bloater,limit=1] 1 player_attack by @p') }, null,
      () => { say('SAVE', S.saveEverything(true, true, true)) }],
  [5, () => {
    let Tabs = Java.loadClass('net.minecraft.world.item.CreativeModeTabs'),
      Registries = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries')
    Tabs.tryRebuildTabContents(L.enabledFeatures(), true, L.registryAccess())
    let names = []; Registries.CREATIVE_MODE_TAB.get(
      Java.loadClass('net.minecraft.resources.ResourceLocation').parse('minecraft:spawn_eggs')).
      getDisplayItems().forEach(i => { if (String(i.id).indexOf('tmoa_outbreak') == 0) names.push(String(i.id)) })
    say('EGGS in the creative tab', names)
  }],
  [20, () => say('SPEED', {mspt: Math.round(S.getAverageTickTimeNanos() / 1e4) / 100})],
]

ServerEvents.tick(event => {
  S = event.server
  P = S.playerList.players.isEmpty() ? null : S.playerList.players.get(0)
  if (!P) return
  L = S.overworld()
  clock++
  if (clock < 60) return
  if (clock == 60) {
    let kept = all().filter(e => e.getTags().contains('saved'))
    if (kept.length) {
      kept.forEach(e => say('LOADED ' + e.type, {health: e.getHealth(), max: e.getMaxHealth(), cooldown: e.cooldown(),
        credit: String(e.nbt.get('LastPlayer')) != 'null'}))
      say('done', 'second start'); step = 9999
    }
  }
  if (step >= STEPS.length) return
  if (watch) watch()
  if (left-- > 0) return
  try {
    let report = step >= 0 && !reported && STEPS[step][3]
    reported = true
    if (report) report()
    step++; reported = false
    if (step >= STEPS.length) { say('done', 'first start'); watch = null; return }
    left = STEPS[step][0]; watch = null
    STEPS[step][1]()
    watch = STEPS[step][2] || null
  } catch (e) { say('FAILED step ' + step, String(e)); left = 5; watch = null }
})
