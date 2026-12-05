// Test script for the Tom's Creative Crafting KubeJS integration (dev only, used by the kubeJsEventsAndSchema game test).
TCCEvents.orderPlaced(event => {
  if (event.amount == 13) event.cancel('No orders of 13, please')
})
TCCEvents.orderFinished(event => {
  event.server.runCommandSilent('scoreboard objectives add tcc_kjs dummy')
  event.server.runCommandSilent('scoreboard players add finished tcc_kjs 1')
  console.info(`TCC test: order ${event.id} finished, ${event.delivered} x ${event.item.id}, orders now ${TCC.orders(event.server).length}`)
})
ServerEvents.recipes(event => {
  event.recipes.tomscreativecrafting.crafting_shapeless_keep_catalyst(
    Item.of('patchouli:guide_book', '{"patchouli:book":"tomscreativecrafting:logistics_ledger"}'),
    ['minecraft:paper', 'create:stock_link'], 'create:stock_link').id('kjs_test:paper_ledger')
})
