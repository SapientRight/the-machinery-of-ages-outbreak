// Test copy only. Takes the pictures the server script asks for.
const Shot = Java.loadClass('net.minecraft.client.Screenshot')
const View = Java.loadClass('net.minecraft.client.CameraType')
let wanted = null, delay = 0
NetworkEvents.dataReceived('outbreak_shot', event => {
  wanted = String(event.data.getString('name'))
  Client.options.hideGui = !event.data.getBoolean('gui')
  Client.options.setCameraType(event.data.getBoolean('behind') ? View.THIRD_PERSON_BACK : View.FIRST_PERSON)
  delay = 4
})
const Hand = Java.loadClass('net.minecraft.world.InteractionHand')
NetworkEvents.dataReceived('outbreak_use', event => { Client.gameMode.useItem(Client.player, Hand.MAIN_HAND) })
ClientEvents.tick(event => {
  if (!wanted || --delay > 0) return
  Shot.grab(Client.gameDirectory, wanted + '.png', Client.getMainRenderTarget(), c => {})
  console.info('PICTURES saved ' + wanted)
  wanted = null
})