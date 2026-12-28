// Test copy only. Walks through places and times of day and logs what body temperature does there.
const options = JsonIO.read('kubejs/config/climate_test.json') || {}
const PLACES = {snowy_plains: 100, desert: 200, forest: 300, taiga: 400, jagged_peaks: 500, savanna: 600, river: 700}
const NOON = 6000, NIGHT = 18000, DAWN = 0
const LEATHER = ['leather_helmet', 'leather_chestplate', 'leather_leggings', 'leather_boots']
const IRON = ['iron_helmet', 'iron_chestplate', 'iron_leggings', 'iron_boots']
// name, place, time, extras. run: ticks to follow the body from the given heat.
let steps = []
let add = (name, place, time, more) => steps.push(Object.assign({name: name, place: place, time: time}, more || {}))
add('plains dawn', 'plains', DAWN)
add('plains noon', 'plains', NOON, {run: 4000})
add('plains midnight', 'plains', NIGHT)
add('plains midnight, soaked by rain', 'plains', NIGHT, {rain: true, run: 14000})
add('forest midnight, soaked by rain', 'forest', NIGHT, {rain: true, run: 14000})
add('river midnight', 'river', NIGHT)
add('taiga noon', 'taiga', NOON)
add('taiga midnight', 'taiga', NIGHT, {run: 14000})
add('snowy plains noon', 'snowy_plains', NOON, {run: 14000})
add('snowy plains midnight', 'snowy_plains', NIGHT, {run: 14000})
add('snowy plains midnight, leather', 'snowy_plains', NIGHT, {armor: LEATHER, run: 14000})
add('snowy plains midnight, leather chest and boots', 'snowy_plains', NIGHT,
  {armor: [null, 'leather_chestplate', null, 'leather_boots'], run: 14000})
add('snowy plains midnight, iron', 'snowy_plains', NIGHT, {armor: IRON})
add('snowy plains midnight, snowfall, leather', 'snowy_plains', NIGHT, {armor: LEATHER, rain: true})
add('snowy plains midnight, torch in hand', 'snowy_plains', NIGHT, {hand: 'torch'})
add('snowy plains midnight, campfire 2 blocks away', 'snowy_plains', NIGHT, {block: ['~2 ~ ~', 'campfire'], heat: -0.8, run: 8000})
add('snowy plains midnight, campfire 5 blocks away', 'snowy_plains', NIGHT, {block: ['~5 ~ ~', 'campfire']})
add('snowy plains midnight, dead campfire', 'snowy_plains', NIGHT, {block: ['~2 ~ ~', 'campfire[lit=false]']})
add('snowy plains midnight, lit furnace', 'snowy_plains', NIGHT, {block: ['~2 ~ ~', 'furnace[lit=true]']})
add('snowy plains midnight, cold furnace', 'snowy_plains', NIGHT, {block: ['~2 ~ ~', 'furnace']})
add('snowy plains midnight, stone hut', 'snowy_plains', NIGHT, {hut: true})
add('snowy plains midnight, stone hut with campfire', 'snowy_plains', NIGHT, {hut: true, block: ['~1 ~ ~', 'campfire']})
add('plains noon, in water', 'plains', NOON, {water: true, run: 6000})
add('plains midnight, in water', 'plains', NIGHT, {water: true, run: 6000})
add('snowy plains noon, in water', 'snowy_plains', NOON, {water: true, run: 6000})
add('jagged peaks midnight, leather', 'jagged_peaks', NIGHT, {armor: LEATHER, run: 14000})
add('savanna noon', 'savanna', NOON, {run: 14000})
add('desert noon', 'desert', NOON, {run: 14000})
add('desert noon, iron', 'desert', NOON, {armor: IRON, run: 14000})
add('desert noon, leather', 'desert', NOON, {armor: LEATHER, run: 14000})
add('desert noon, iron and fire resistance', 'desert', NOON, {armor: IRON, effect: 'fire_resistance'})
add('desert noon, stone hut', 'desert', NOON, {hut: true, heat: 0.7, run: 6000})
add('desert noon, in water', 'desert', NOON, {water: true, heat: 0.7, run: 6000})
add('desert midnight', 'desert', NIGHT)
add('underground, snowy plains', 'snowy_plains', NIGHT, {deep: true, heat: -0.8, run: 6000})
add('underground, desert', 'desert', NOON, {deep: true})
add('back to plains noon after freezing', 'plains', NOON, {heat: -0.9, run: 8000})
add('nether', 'nether', NOON, {run: 14000})
add('nether, iron', 'nether', NOON, {armor: IRON, run: 14000})
add('nether, fire resistance', 'nether', NOON, {effect: 'fire_resistance'})
add('end', 'end', NOON, {run: 14000})
add('end, leather', 'end', NOON, {armor: LEATHER})
// Real days and nights, with the sun moving.
add('snowy plains, a whole night', 'snowy_plains', 12000, {cycle: true, run: 12000})
add('snowy plains, a whole night in leather', 'snowy_plains', 12000, {cycle: true, armor: LEATHER, run: 12000})
add('plains, a whole day and night', 'plains', 0, {cycle: true, run: 24000})
add('desert, a whole day', 'desert', 0, {cycle: true, run: 12000})
add('desert, a whole day in iron', 'desert', 0, {cycle: true, armor: IRON, run: 12000})
add('death by cold', 'snowy_plains', NIGHT, {heat: -0.84, run: 14000, mortal: true})
add('death by heat', 'nether', NOON, {heat: 0.84, armor: IRON, run: 14000, mortal: true})
if (options.season) {
  // Every season in the list walks through a few places. The pack starts in early spring.
  let wanted = {
    EARLY_SPRING: /^(plains (dawn|noon|midnight|midnight,
      soaked by rain)|forest midnight.*|taiga (noon|midnight)|river midnight|plains midnight, in water|plains, a whole day and night)$/,
    MID_WINTER: /^(plains (noon|midnight)|forest midnight.*|taiga midnight|snowy plains midnight(, leather|,
      stone hut with campfire)?|underground, snowy plains|desert noon|plains, a whole.*)$/,
    MID_SUMMER: /^(plains noon|plains midnight|snowy plains (noon|midnight)|taiga noon|plains, a whole.*)$/
  }
  let chosen = []
  String(options.season).split(',').forEach(season => {
    let own = steps.filter(s => wanted[season].test(s.name))
    // Winter clothes and armor in the ordinary biome.
    if (season == 'MID_WINTER') own.push({name: 'plains midnight, leather', place: 'plains', time: NIGHT, armor: LEATHER,
      run: 14000}, {name: 'plains, a winter night', place: 'plains', time: 12000, cycle: true, run: 12000},
      {name: 'plains, a winter night in leather', place: 'plains', time: 12000, cycle: true, armor: LEATHER, run: 12000},
        {name: 'plains midnight, campfire 2 blocks away', place: 'plains', time: NIGHT, block: ['~2 ~ ~', 'campfire']})
    if (season == 'MID_SUMMER') own.push({name: 'plains, a summer day in iron', place: 'plains', time: 0, cycle: true,
      armor: IRON, run: 12000})
    own.forEach(s => chosen.push(Object.assign({}, s, {season: season, name: season + ' ' + s.name})))
  })
  steps = chosen
}
if (options.triage) steps = steps.filter(s => /death|plains midnight, leather$|snowy plains midnight$|desert noon$|desert noon,
  iron$|nether$|snowy plains noon, in water/.test(s.name))

if (options.only) steps = steps.filter(s => new RegExp(options.only).test(s.name))

let t = 0, at = -1, since = 0, marks = [], low = 0, worst = 0, died = false, tail = 0, prepare = 90, wasWet = true
let round = n => Math.round(n * 100) / 100
let end = 0
const SHOTS = [[-0.3, 'cold_mild'], [-0.7, 'cold_severe'], [0.5, 'hot_moderate'], [0.95, 'hot_extreme'], [0, 'comfortable']]
PlayerEvents.respawned(event => { died = true })

ServerEvents.tick(event => {
  let server = event.server
  let player = server.playerList.players.isEmpty() ? null : server.playerList.players.get(0)
  if (!player) return
  t++
  let run = c => server.runCommandSilent(c)
  let say = c => server.runCommand('execute as @p at @s run ' + c)
  let survivor = () => player.nbt.getCompound('neoforge:attachments').getCompound('tmoa_outbreak:survivor')
  let heat = () => survivor().getFloat('body_heat')
  let log = text => console.info('CLIMATE ' + text)
  // What Triage itself thinks about heat, cold and illness.
  let triage = () => {
    if (!options.triage) return ''
    let real = Java.loadClass('com.claudemods.triage.body.Body').of(player)
    let degrees = Java.loadClass('com.claudemods.triage.body.Temperature').of(real).readout()
    let body = String(player.nbt.getCompound('neoforge:attachments').getCompound('triage:body'))
    return `, TRIAGE thermometer ${degrees}, chill ${round(real.chill)}, `
      + (body.match(/[a-z_]*(heat|chill|disease)[a-z_]*:(\{[^{}]*(\{[^{}]*\}[^{}]*)*\}|\[[^\]]*\]|[^,}]*)/gi) || ['no illness']).join(' ')
  }
  if (t == 1 && server.persistentData.getBoolean('climate_saved')) t = 1000000
  if (t >= 1000000) {
    // Second start of the same world.
    if (t == 1000005) log('after loading: body heat ' + round(heat()) + ', ' + player.nbt.get('NeoForgeData'))
    if (t == 1000060) player.sendData('climate_quit', {})
    return
  }
  if (t == 1) {
    ['gamerule doMobSpawning false', 'gamerule doDaylightCycle false', 'gamerule doWeatherCycle false',
      'gamerule randomTickSpeed 0', 'gamerule doImmediateRespawn true',
      'gamerule commandModificationBlockLimit 1000000', 'gamerule naturalRegeneration false',
        'gamerule sendCommandFeedback true', 'gamerule doFireTick false',
      'difficulty hard', 'weather clear', 'gamemode survival @a', 'effect give @a resistance infinite 4 true',
        'setworldspawn 0 64 0', 'forceload add -32 -32 31 31',
      'execute in the_nether run forceload add -16 -16 15 15', 'execute in the_end run forceload add -16 -16 15 15'].forEach(run)
    for (let name in PLACES) run(`forceload add ${PLACES[name] - 16} -16 ${PLACES[name] + 31} 31`)
  }
  if (t == 200) for (let name in PLACES) server.runCommand(`fillbiome ${PLACES[name] - 16} -60 -16 ${PLACES[name] + 31} 200 31 ${name}`)
  if (t < 240) return

  let step = steps[at]
  if (step && since >= 0) {
    since++
    if (since == 2 && prepare > 90) run('tick sprint ' + (prepare - 50) + 't')
    if (since == prepare) {
      run('time set ' + step.time)
      run('gamerule doDaylightCycle ' + !!step.cycle)
      say('outbreak climate ' + (step.heat || 0))
      if (step.run) run(`tick sprint ${step.run + 200}t`)
      marks = []
      low = 0
      worst = 0
      return
    }
    if (since < prepare) return
    let done = !step.run
    if (step.run && since % 20 == 0) {
      let now = heat(), seconds = Math.round((since - prepare) / 20)
      let stage = [0.25, 0.45, 0.65, 0.85].filter(s => Math.abs(now) >= s).length
      if (stage != low && !died) marks.push(`stage ${stage} at ${seconds}s`)
      low = stage
      if (Math.abs(now) > Math.abs(worst)) worst = now
      if (died) {
        log(`RESULT ${step.name}: ${marks.join(', ')}, dead at ${seconds}s`)
        done = true
        tail = 60
      } else if (since - prepare >= step.run) {
        log(`RESULT ${step.name}: ${marks.join(', ') || 'no change of stage'}, worst ${round(worst)}, ` +
          `body heat ${round(now)} after ${seconds}s, ` +
      `health ${round(player.health)}, food ${player.foodData.foodLevel}${triage()}`)
        done = true
      }
    }
    if (!done) return
    died = false
    run('tick sprint stop')
    run('gamerule doDaylightCycle false')
    since = -1
    return
  }
  if (tail > 0) {
    if (--tail == 0) log(`new life: body heat ${round(heat())}, health ${player.health}`)
    return
  }
  at++
  step = steps[at]
  if (step) {
    let x = PLACES[step.place] || 0, y = step.deep ? 24 : 64
    let dim = step.place == 'nether' ? 'the_nether' : step.place == 'end' ? 'the_end' : 'overworld'
    if (dim != 'overworld') { x = 0; y = 100 }
    let here = `execute in ${dim} positioned ${x} ${y} 0 run `
    let commands = ['clear @a', 'effect clear @a', 'time set ' + step.time, step.rain ? 'weather rain' : 'weather clear']
    commands.forEach(run)
    if (step.season) server.runCommand('season set ' + step.season.toLowerCase())
    if (dim == 'overworld' && !step.deep) {
      run(here + 'fill ~-8 ~ ~-8 ~8 ~6 ~8 air')
      run(here + 'fill ~-8 ~-2 ~-8 ~8 ~-1 ~8 grass_block')
    } else {
      run(here + 'fill ~-8 ~-1 ~-8 ~8 ~5 ~8 stone hollow')
    }
    if (step.hut) run(here + 'fill ~-3 ~-1 ~-3 ~3 ~4 ~3 stone hollow')
    if (step.water) run(here + 'fill ~-2 ~-2 ~-2 ~2 ~-1 ~2 water')
    if (step.block) run(here + 'setblock ' + step.block[0] + ' ' + step.block[1])
    run(`execute in ${dim} run tp @p ${x + 0.5} ${step.water ? y - 2 : y} 0.5 90 0`)
    run('effect give @a instant_health 1 10')
    if (!step.mortal) run('effect give @a resistance infinite 4 true')
    if (step.effect) run(`effect give @a ${step.effect} infinite 0 true`)
    if (step.armor) step.armor.forEach((piece, i) => {
      if (piece) run(`item replace entity @p armor.${['head', 'chest', 'legs', 'feet'][i]} with ${piece}`) })
    if (step.hand) run('item replace entity @p weapon.mainhand with ' + step.hand)
    // Time to get soaked, or dry again.
    prepare = step.rain ? 1500 : wasWet ? 2700 : 90
    wasWet = !!(step.rain || step.water)
    player.foodData.setFoodLevel(20)
    player.foodData.setSaturation(0)
    log('PLACE ' + step.name)
    since = 0
    return
  }

  // Food, pictures and the save.
  end++
  let eat = (tick, item, before) => {
    if (end == tick) {
      run('item replace entity @p weapon.mainhand with ' + item)
      player.foodData.setFoodLevel(6)
    }
    if (end == tick + 10) { run('execute as @p run outbreak climate ' + before); player.sendData('climate_eat', {on: true}) }
    if (end == tick + 70) { player.sendData('climate_eat', {on: false});
      log(`FOOD ${item}: from ${before} to ${round(heat())}, hand now ${player.mainHandItem.id}`) }
  }
  if (end == 1) { ['tick sprint stop', 'clear @a', 'time set 6000', 'weather clear', 'effect clear @a',
    'fill -8 64 -8 8 70 8 air', 'tp @p 0.5 64 0.5 90 0'].forEach(run) }
  eat(80, 'mushroom_stew', -0.8)
  eat(160, 'mushroom_stew', -0.05)
  eat(240, 'melon_slice', 0.8)
  if (end == 330) {
    ['item replace entity @p weapon.mainhand with iron_sword', 'time set 12500', 'tp @p 100.5 64 0.5 -90 4'].forEach(run)
    player.foodData.setFoodLevel(20)
  }
  if (options.icons && end == 395) run('execute as @p run outbreak infect 60000')
  SHOTS.forEach((shot, i) => {
    let from = 400 + i * 40
    if (end >= from && end < from + 40 && end % 5 == 0) run('execute as @p run outbreak climate ' + shot[0])
    if (end == from + 30) player.sendData('climate_shot', {name: 'climate_' + shot[1]})
  })
  // Breath in the cold comes at random, so look several times.
  if (end >= 700 && end < 900 && end % 5 == 0) player.sendData('climate_shot',
    {name: 'climate_breath_' + (end - 700) / 5, front: end >= 800})
  if (end == 645) run('gamemode creative @a')
  if (end == 685) run('gamemode survival @a')
  if (end == 680) {
    log('creative: body heat ' + heat())
  }
  if (end == 910) run('execute as @p run outbreak climate -0.6')
  if (end == 914) {
    log('before saving: body heat ' + round(heat()))
    server.persistentData.putBoolean('climate_saved', true)
    player.sendData('climate_quit', {})
  }
})
