// Test copy only. Drives a check of the settings screen and of a saved world from the client. Log lines start with VP.
// kubejs/config/settings_test.json names the part: "old" writes a world with an older version, "new" opens it again and tests
// the screen in three languages, "hits" looks at wounds, "pack" only does the screen, and
// "short" only looks at status, hordes and creatures.
const SCShot = Java.loadClass('net.minecraft.client.Screenshot')
const SCModList = Java.loadClass('net.neoforged.neoforge.client.gui.ModListScreen')
const SCAbstractButton = Java.loadClass('net.minecraft.client.gui.components.AbstractButton')
const SCText = Java.loadClass('net.minecraft.client.resources.language.I18n')
const SC_KEY = 'tmoa_outbreak.configuration.'
let scPlan = JsonIO.read('kubejs/config/settings_test.json'), scSteps = null, scWait = 0, scHold = false

function scSay(text) { console.info('VP ' + text) }
function scRun(command) { Client.player.connection.sendCommand(command) }
function scShot(name) { SCShot.grab(Client.gameDirectory, 'vp_' + name + '.png', Client.getMainRenderTarget(), c => {}) }
// The way of a player: the Mods menu, this mod, the button Config.
function scOpen() {
  let list = new SCModList(null), config = null
  Client.setScreen(list)
  list.children().forEach(part => {
    if (!part.children) return
    part.children().forEach(row => { if (row.getInfo && String(row.getInfo().getModId()) == 'tmoa_outbreak') list.setSelected(row) })
  })
  let label = String(SCText.get('fml.menu.mods.config'))
  list.children().forEach(w => { if (w instanceof SCAbstractButton && String(w.getMessage().getString()) == label) config = w })
  scSay('CONFIG BUTTON ' + label + ' active ' + (config && config.active))
  config.onPress()
}
// Rows of the settings list hold a text and a button. The row with this text is the one to press.
function scPress(key) {
  let label = String(SCText.get(SC_KEY + key)), done = false
  let texts = []
  Client.screen.children().forEach(part => {
    if (!part.children) return
    part.children().forEach(row => {
      if (!row.children || done) return
      let words = [], button = null
      row.children().forEach(w => { words.push(String(w.getMessage().getString())); if (w instanceof SCAbstractButton) button = w })
      texts.push(words.join('='))
      if (button && words.some(w => w == label || w == label + '...')) { button.onPress(); done = true }
    })
  })
  scSay((done ? 'PRESSED ' : 'NOT FOUND ') + label + (done ? '' : ' in ' + texts.join(' | ')))
}
// The two files are plain buttons of the first screen.
function scFile(which) {
  let label = String(SCText.get(SC_KEY + 'section.tmoa.outbreak.' + which + '.toml')), done = false, texts = []
  let look = part => {
    if (part instanceof SCAbstractButton) {
      texts.push(String(part.getMessage().getString()))
      if (!done && String(part.getMessage().getString()).indexOf(label) >= 0) { done = true; part.onPress() }
    }
    if (!done && part.children) part.children().forEach(look)
  }
  Client.screen.children().forEach(look)
  scSay((done ? 'FILE ' : 'NO FILE ') + label + (done ? '' : ' in ' + texts.join(' | ')))
}
function scLanguage(code) {
  scHold = true
  Client.getLanguageManager().setSelected(code)
  Client.options.languageCode = code
  Client.reloadResourcePacks().thenRun(() => { scHold = false })
}
function scTour(code) {
  return [[20, () => scLanguage(code)], [40, () => scOpen()], [10, () => scShot('first_' + code)], [5, () => scFile('common')],
    [10, () => scShot('common_' + code)], [5, () => scPress('wounds')], [10, () => scShot('wounds_' + code)],
    [1, () => scSay('TOOLTIP ' + Component.translatable(SC_KEY + 'wounds.armorBlockPerPoint.tooltip').getString())],
    [5, () => Client.screen.onClose()], [5, () => scPress('specials')], [10, () => scShot('specials_' + code)],
    [5, () => scPress('specials.screamer')], [10, () => scShot('screamer_' + code)], [5, () => Client.screen.onClose()],
    [5, () => Client.screen.onClose()], [5, () => scPress('climate')], [10, () => scShot('climate_' + code)],
    [5, () => Client.screen.onClose()], [5, () => Client.screen.onClose()], [5, () => scFile('client')],
    [10, () => scShot('client_' + code)], [5, () => Client.setScreen(null)]]
}
function scBaby(tag) {
  return [[20, () => scRun('summon zombie ~3 ~ ~ {IsBaby:1b,NoAI:1b,PersistenceRequired:1b,Tags:["' + tag + '"]}')],
    [20, () => scRun('execute as @e[type=zombie,tag=' + tag + ',limit=1] run data get entity @s IsBaby')]]
}
const SC_START = [[100, () => scRun('gamerule doDaylightCycle false')], [2, () => scRun('gamerule doMobSpawning false')],
  [2, () => scRun('difficulty normal')], [2, () => scRun('kill @e[type=!player]')], [20, () => scRun('outbreak status')]]
const SC_CREATURES = [[10, () => scRun('gamemode creative')]]
;['stalker', 'screamer', 'bloater', 'brute'].forEach((kind, i) => {
  SC_CREATURES.push([5, () => scRun('summon tmoa_outbreak:' + kind + ' ^' + (3 - i * 2) + ' ^ ^6 {NoAI:1b,PersistenceRequired:1b}')])
})
SC_CREATURES.push([40, () => scShot('creatures')], [5, () => scRun('kill @e[type=!player]')])
const SC_PARTS = {
  old: [[10, () => scRun('gamemode survival')], [5, () => scRun('outbreak infect 30000')], [5, () => scRun('outbreak climate -0.6')],
    [5, () => scRun('summon zombie ~4 ~ ~ {NoAI:1b,PersistenceRequired:1b,Tags:["kept"]}')], [30, () => scRun('outbreak status')],
    [5, () => scRun('data get entity @e[tag=kept,limit=1] Health')], [20, () => scRun('save-all flush')]],
  new: [[5, () => scRun('data get entity @e[tag=kept,limit=1] Health')]].concat(scBaby('before'),
    [[5, () => scOpen()], [10, () => scFile('common')], [10, () => scPress('infected')], [10, () => scPress('infected.babies')],
      [10, () => scShot('babies_on')], [5, () => Client.screen.onClose()], [5, () => Client.screen.onClose()],
      [5, () => Client.screen.onClose()], [20, () => Client.setScreen(null)]], scBaby('after'),
    SC_CREATURES, scTour('en_us'), scTour('tr_tr'), scTour('ru_ru'), [[20, () => scLanguage('en_us')]]),
  // Three blows of a zombie. Set the infection chances of the config to 1 first.
  hits: [[5, () => scRun('gamemode survival')], [5, () => scRun('outbreak cure')],
    [5, () => scRun('summon zombie ~2 ~ ~ {NoAI:1b,PersistenceRequired:1b,Tags:["biter"]}')]].concat(
    [1, 2, 3].map(i => [30, () => scRun('damage @s 4 minecraft:mob_attack by @e[tag=biter,limit=1]')]),
    [[20, () => scRun('outbreak status')], [5, () => scRun('data get entity @s neoforge:attachments')], [10, () => scShot('hits')]]),
  pack: SC_CREATURES.concat(scTour('tr_tr'), scTour('ru_ru'), scTour('en_us')),
  short: SC_CREATURES.concat([[10, () => scRun('gamemode survival')], [5, () => scRun('effect give @s resistance 30 3')],
    [5, () => scRun('summon zombie ~1 ~ ~ {Tags:["biter"],PersistenceRequired:1b}')], [200, () => scRun('kill @e[type=!player]')],
    [10, () => scRun('outbreak status')], [5, () => scRun('time set 18000')], [5, () => scRun('gamerule doMobSpawning true')],
    [40, () => scRun('outbreak horde')], [5, () => scRun('execute if entity @e[type=zombie]')], [5, () => scRun('outbreak climate')],
    [20, () => scRun('outbreak infect 60000')], [100, () => scShot('ill')]])
}
ClientEvents.tick(event => {
  if (!Client.player || !Client.level || scHold) return
  if (!scSteps) {
    scSay('PART ' + scPlan.part)
    // An older world is looked at before anything in it is cleared.
    let start = scPlan.part == 'new' ? SC_START.filter((s, i) => i != 3) : SC_START
    scSteps = start.concat(SC_PARTS[scPlan.part], [[60, () => { scSay('DONE'); Client.stop() }]])
    scWait = scSteps[0][0]
  }
  if (!scSteps.length || --scWait > 0) return
  let step = scSteps.shift()
  try { step[1]() } catch (e) { scSay('ERROR ' + e) }
  if (scSteps.length) scWait = scSteps[0][0]
})