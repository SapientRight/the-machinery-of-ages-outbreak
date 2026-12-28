// Test copy only, in server_scripts. Proves that refusing an infected early (1.8.2) leaves as many mobs as refusing it late.
// Rounds of both ways take turns in one game and one place: clear all monsters, wait for a new count, then let the night
// spawn. The player is creative, so nobody is hunted and no horde or street of a city adds infected of its own.
// Afterwards: python tools/game/spawn_rounds.py <logs/latest.log>
const SR_WAY = Java.loadClass('dev.tmoa.outbreak.horde.RefusedSpawns')
const SR_CAP = Java.loadClass('dev.tmoa.outbreak.horde.SpawnCap')
const SR_ROUNDS = 16, SR_REST = 140, SR_LENGTH = 800, SR_LOOKS = [100, 200, 400, 800]
let srRound = 0, srTick = -100, srRefused = 0, srTime = 0

const srInfected = type => /^minecraft:(zombie|husk|drowned|zombie_villager)$|^tmoa_outbreak:/.test(type)

function srMobs(level) {
  let found = []
  level.getEntities().forEach(e => { if (e.isMonster()) found.push(e) })
  return found
}

function srLook(player, tick) {
  let kinds = {}, infected = 0, others = 0, babies = 0, runners = 0
  srMobs(player.level).forEach(e => {
    let type = String(e.getType())
    kinds[type] = (kinds[type] || 0) + 1
    if (!srInfected(type)) { others++; return }
    infected++
    if (e.isBaby()) babies++
    if (e.nbt.getCompound('NeoForgeData').getBoolean('tmoa_outbreak_runner')) runners++
  })
  console.info('VP LOOK ' + JSON.stringify({ round: srRound, way: srRound % 2 == 0 ? 'late' : 'early', tick: tick,
    infected: infected, others: others, babies: babies, runners: runners, refused: SR_CAP.refused() - srRefused,
    ms: Math.round(srTime / tick / 1000) / 1000, kinds: kinds }))
}

ServerEvents.tick(event => {
  let server = event.server
  if (srRound >= SR_ROUNDS || server.playerList.players.isEmpty()) return
  let player = server.playerList.players.get(0)
  let run = command => server.runCommandSilent('execute as ' + player.username + ' at @s run ' + command)
  srTick++
  if (srTick < 0) return
  if (srTick == 0) {
    ['gamerule doMobSpawning false', 'gamerule doDaylightCycle false', 'gamerule doWeatherCycle false', 'weather clear', 'time set 18000',
      'difficulty normal', 'gamemode creative'].forEach(run)
    srMobs(player.level).forEach(e => e.discard())
    SR_WAY.setEnabled(srRound % 2 == 1)
    return
  }
  // The mod counts its infected every 100 ticks, so the rest is longer than that.
  if (srTick < SR_REST) return
  if (srTick == SR_REST) {
    run('gamerule doMobSpawning true')
    srRefused = SR_CAP.refused(); srTime = 0
    return
  }
  let tick = srTick - SR_REST
  srTime += server.getTickTimesNanos()[(server.getTickCount() + 99) % 100] / 1000
  if (SR_LOOKS.indexOf(tick) >= 0) srLook(player, tick)
  if (tick < SR_LENGTH) return
  srRound++
  srTick = -1
  if (srRound == SR_ROUNDS) {
    run('gamerule doMobSpawning false')
    SR_WAY.setEnabled(true)
    console.info('VP DONE')
  }
})