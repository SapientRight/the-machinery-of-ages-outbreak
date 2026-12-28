// Test copy only. Poses the special infected on flat ground and asks the client for pictures.
const KINDS = ['brute', 'screamer', 'stalker', 'bloater']
let t = 0
ServerEvents.tick(event => {
  let server = event.server
  let player = server.playerList.players.isEmpty() ? null : server.playerList.players.get(0)
  if (!player) return
  t++
  let level = server.overworld()
  let run = c => server.runCommandSilent(c)
  let clear = () => level.getEntities().forEach(e => { if (!e.player) e.discard() })
  let shot = name => player.sendData('outbreak_shot', {name: name, gui: false, behind: false})
  let stand = (x, y, z, yaw, pitch) => { run(`setblock ${Math.floor(x)} ${Math.floor(y) - 1} ${Math.floor(z)} barrier`);
    run(`tp @p ${x} ${y} ${z} ${yaw} ${pitch}`) }
  let put = (kind, x, z, yaw, tag) => run(`summon tmoa_outbreak:${kind} ${x} 64 ${z} {NoAI:1b,Silent:1b,PersistenceRequired:1b,` +
  `Rotation:[${yaw}f,0f],Tags:["${tag || 'pose'}"]}`)
  let act = (tag, action) => level.getEntities().forEach(e => { if (e.getTags().contains(tag)) e.act(action) })
  if (t == 20) ['gamerule doMobSpawning false', 'gamerule doDaylightCycle false', 'gamerule sendCommandFeedback false',
    'weather clear', 'difficulty hard', 'gamemode creative @a', 'time set 3000'].forEach(run)
  // Every 60 ticks another set: all sides first, then the abilities.
  let round = Math.floor((t - 100) / 60), part = (t - 100) % 60
  if (t < 100) return
  if (round < 4) {
    let kind = KINDS[round], near = {brute: 5.4, screamer: 4.2, stalker: 3.4, bloater: 4.2}[kind]
    if (part == 0) {
      clear()
      stand(0.5, kind == 'stalker' ? 64 : 64.3, 0.5, 0, kind == 'stalker' ? 14 : 5)
      let gap = kind == 'brute' ? 3.1 : 2.3
      put(kind, 0.5 + gap, near + 0.5, 180); put(kind, 0.5, near + 0.5, 90); put(kind, 0.5 - gap, near + 0.5, 40)
    }
    if (part == 40) shot(kind)
  } else if (round == 4) {
    if (part == 0) {
      clear(); stand(0.5, 64.3, 0.5, 0, 5)
      put('brute', 4.6, 7, 165, 'slam'); put('brute', 0.5, 7, 150, 'charge'); put('brute', -3.8, 7, 200, 'blow')
    }
    if (part == 16) act('slam', 2)
    if (part == 23) act('charge', 3)
    if (part == 39) act('blow', 1)
    if (part == 40) shot('act_brute')
  } else if (round == 5) {
    if (part == 0) {
      clear(); stand(0.5, 64.3, 0.5, 0, 5)
      put('screamer', 2.6, 4.2, 170, 'draw'); put('screamer', 0.5, 4.2, 180, 'loud'); put('screamer', -1.7, 4.2, 100, 'loud')
    }
    if (part == 1) act('loud', 1)
    if (part == 16) act('draw', 1)
    if (part == 40) shot('act_screamer')
  } else if (round == 6) {
    if (part == 0) {
      clear(); stand(0.5, 64, 0.5, 0, 12)
      put('stalker', 2.7, 4.2, 160, 'crouch'); put('stalker', -1.7, 4.4, 200, 'leap')
    }
    if (part == 32) act('crouch', 1)
    if (part == 40) { act('leap', 2); shot('act_stalker') }
  } else if (round == 7) {
    if (part == 0) {
      clear(); stand(0.5, 64.3, 0.5, 0, 5)
      put('bloater', 2.9, 4.9, 180, 'none'); put('bloater', -1.3, 4.9, 170, 'swell')
    }
    if (part == 3) act('swell', 1)
    if (part == 40) shot('act_bloater')
  } else if (round == 8) {
    if (part == 0) {
      clear(); stand(0.5, 64.5, 0.5, 0, 6)
      run('summon zombie 0.5 64 9.5 {NoAI:1b,Silent:1b,Rotation:[180f,0f]}')
      put('brute', 3.6, 7.5, 155); put('screamer', 0.2, 5.6, 175); put('stalker', 1.6, 4.2, 165); put('bloater', -3.2, 6.6, 205)
    }
    if (part == 40) shot('group')
  } else if (round == 9) {
    if (part == 0) { run('time set 18000'); run('effect clear @p') }
    if (part == 40) shot('group_night')
  }
  // The same four in the street of scene.py at dusk.
  if (round == 10) {
    if (part == 0) { clear(); run('forceload add -150 -48 24 48'); run('time set 12500') }
    if (part == 10) { run('function scene:build0'); run('function scene:build1') }
    if (part == 30) stand(1.5, 65, 0.5, 90, 3)
    if (part == 32) {
      ['setblock -5 64 -3 air', 'setblock -4 64 -3 air', 'setblock -4 64 -4 air',
        'fill -8 64 -4 2 64 4 air replace short_grass', 'fill -8 64 -4 2 64 4 air replace fern'].forEach(run)
      put('brute', -7.5, 2.8, -80); put('screamer', -5.4, 0.1, -95); put('stalker', -3.2, 1.7, -105); put('bloater', -5.8, -2.3, -72)
      for (let i = 0; i < 14; i++) run(`summon zombie ${-12 - i * 1.7} 64 ${(i * 37 % 8) - 3.5} {NoAI:1b,Silent:1b,Rotation:[-90f,0f]}`)
    }
  }
  if (round == 11 && part == 20) shot('street')
  if (round == 11 && part == 30) KINDS.forEach((k, i) => run(`item replace entity @p hotbar.${i} with tmoa_outbreak:${k}_spawn_egg`))
  if (round == 11 && part == 45) player.sendData('outbreak_shot', {name: 'eggs', gui: true, behind: false})
  if (round == 11 && part == 58) { console.info('MOBS pictures done'); clear() }
})
