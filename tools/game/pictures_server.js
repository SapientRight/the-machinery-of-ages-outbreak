// Test copy only. Lets the infected loose on the street of scene.py and asks the client for pictures.
let t = 0
ServerEvents.tick(event => {
  let server = event.server
  let player = server.playerList.players.isEmpty() ? null : server.playerList.players.get(0)
  if (!player) return
  t++
  let level = server.overworld()
  let run = c => server.runCommandSilent(c)
  let state = () => String(player.nbt.get('neoforge:attachments'))
  let clear = () => level.getEntities().forEach(e => { if (!e.player) e.discard() })
  let shot = (name, gui, behind) => player.sendData('outbreak_shot', {name: name, gui: !!gui, behind: !!behind})
  // An invisible block carries the camera when it stands above the ground.
  let stand = (x, y, z, yaw, pitch) => {
    if (y > 64) run(`setblock ${Math.floor(x)} ${y - 1} ${Math.floor(z)} barrier`)
    run(`tp @p ${x} ${y} ${z} ${yaw} ${pitch}`)
  }
  let crowd = (count, from, to) => {
    for (let i = 0; i < count; i++) {
      let x = -(from + (to - from) * Math.pow((i + Math.random()) / count, 1.2)), z = -3.5 + Math.random() * 8
      run(`execute unless block ${Math.floor(x)} 64 ${Math.floor(z)} #minecraft:mineable/pickaxe ` +
    `run summon zombie ${x.toFixed(2)} 64 ${z.toFixed(2)} {PersistenceRequired:1b,Rotation:[-90f,0f]}`)
    }
  }
  if (t == 20) {
    ['gamerule doMobSpawning false', 'gamerule doDaylightCycle false', 'gamerule doFireTick false',
      'gamerule sendCommandFeedback false', 'gamerule randomTickSpeed 0',
      'gamerule mobGriefing false', 'weather clear', 'difficulty hard', 'gamemode creative @a', 'tp @p 0.5 90 0.5',
        'forceload add -150 -48 24 48'].forEach(run)
  }
  if (t == 100) { for (let i = 0; i < 6; i++) run('function scene:build' + i); run('time set 12600') }
  if (t == 200) {
    ['effect give @a resistance infinite 4 true', 'gamemode survival @a', 'item replace entity @p weapon.mainhand with iron_sword',
      'item replace entity @p armor.chest with leather_chestplate', 'item replace entity @p armor.legs with iron_leggings',
        'item replace entity @p armor.feet with leather_boots'].forEach(run)
  }
  // 1: the street at dusk
  if (t == 200) { clear(); stand(1.5, 66, 0.5, 90, 4); crowd(38, 9, 60) }
  if (t == 225 || t == 240) { stand(1.5, 66, 0.5, 90, 4); shot('street_' + t) }
  // 2: a survivor in front of them
  if (t == 250) { clear(); stand(-2.5, 64, 0.5, 90, 0); crowd(34, 9, 45) }
  if (t == 272 || t == 284) { stand(-2.5, 64, 0.5, 90, 6); shot('survivor_' + t, false, true) }
  // 3: from a roof
  if (t == 300) { clear(); stand(0.5, 77, 4.5, 97, 24); crowd(60, 6, 70) }
  if (t == 325 || t == 340) { stand(0.5, 77, 4.5, 97, 24); shot('roof_' + t) }
  // 4: night, with the fog of the mod
  if (t == 350) { clear(); run('time set 18000'); stand(0.5, 65, 0.5, 90, 2); crowd(34, 8, 45) }
  if (t == 380 || t == 392) { stand(0.5, 65, 0.5, 90, 2); shot('night_' + t) }
  // 5: hits without the resistance, with every icon on the screen
  if (t == 400) { clear(); run('time set 12600'); stand(-2.5, 64, 0.5, 90, 0); crowd(24, 6, 30);
    run('execute as @p run outbreak infect 60000'); run('effect clear @a resistance') }
  if (t == 412 || t == 424 || t == 436) run('damage @p 2 minecraft:mob_attack by @e[type=zombie,limit=1,sort=nearest]')
  if (t == 428 || t == 440) { stand(-2.5, 64, 0.5, 90, 0); shot('hurt_' + t, true) }
  if (t == 446) shot('done', true)
})
