// Test copy only. Pictures, eating and a clean exit for climate_server.js.
const Shot = Java.loadClass('net.minecraft.client.Screenshot')
const Hand = Java.loadClass('net.minecraft.world.InteractionHand')
const View = Java.loadClass('net.minecraft.client.CameraType')
let wanted = null, delay = 0
NetworkEvents.dataReceived('climate_shot', event => { wanted = String(event.data.getString('name')); delay = 4;
  Client.options.setCameraType(event.data.getBoolean('front') ? View.THIRD_PERSON_FRONT : View.FIRST_PERSON) })
NetworkEvents.dataReceived('climate_eat', event => {
  let on = event.data.getBoolean('on')
  Client.options.keyUse.setDown(on)
  if (on) Client.gameMode.useItem(Client.player, Hand.MAIN_HAND)
})
NetworkEvents.dataReceived('climate_quit', event => { Client.stop() })
ClientEvents.tick(event => {
  if (!wanted || --delay > 0) return
  Shot.grab(Client.gameDirectory, wanted + '.png', Client.getMainRenderTarget(), c => {})
  console.info('CLIMATE picture ' + wanted)
  wanted = null
})
