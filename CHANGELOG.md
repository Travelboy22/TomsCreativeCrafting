# Tom's Creative Crafting 1.2.1 (Minecraft 1.20.1 Forge)

## Fixed

- **Craftable items' tooltip read "Air" in the terminal.** Tom's Simple Storage 1.20.1 shows a terminal entry's tooltip with its stored count, and a craftable item with none stored is an empty stack on 1.20.1. The tooltip now names the item and shows the "click to order" hint. 1.21.1 was not affected.

# Tom's Creative Crafting 1.2.0 (Minecraft 1.21.1 NeoForge and 1.20.1 Forge)

## New

- **Interface Links.** A Create Stock Link placed straight on a storage block links the whole storage to its logistics network, with no packager. Hosts are the block tag `tomscreativecrafting:link_hosts` (default `toms_storage:inventory_interface` on 1.21.1, `toms_storage:ts.inventory_cable_connector` on 1.20.1); any block with an item handler works. Implemented with mixins on `PackagerLinkBlockEntity` (summary and request processing), `LogisticsManager` (one inventory identifier per Tom's storage, so several links count the storage once) and `PackagerBlockEntity` (direct deliveries).
- **Direct delivery.** A request from an Interface Link goes straight into the loaded packager, within `links.directRange` blocks, whose sign matches the address. The packager unpacks it into its machine through Create's unpacking handlers. Items leave storage only once the machine has room; a delivery waits up to `links.deliveryTimeoutTicks`.
- **Frogport routing.** When no sign matches, a packager on any interface of the same storage packs the order the normal Create way, so it can travel by Frogport and chain conveyor, belt or chute.
- **Arrivals.** Items arriving in a linked storage settle Create's request promises, checked every `links.arrivalCheckInterval` ticks.
- **Order screens in Tom's style.** Order and Orders screens use Tom's grey panels. A status too long for its row ends in "..."; hovering the order shows all of it, wrapped. The progress bar sits just left of the count, so large counts never overlap it.
- **Tom's Applicable Energies support.** When that mod is installed it runs the terminal's orders, and this mod's factory gauges join its order system as a recipe source through its API (`compileOnly` against `libs/tomsapplicableenergies-api-1.0.0.jar`).
- **Middle-click** an in-stock craftable item to order more of it.
- **Configuration.** New server options under `[links]`: `interfaceLinks`, `directDelivery`, `directRange`, `deliveryTimeoutTicks`, `arrivalCheckInterval`. New client config `tomscreativecrafting-client.toml`: `terminal.showCraftables`, `terminal.showOrdersButton`. Existing `[orders]` options are unchanged.
- **KubeJS (optional, 2101.x on 1.21.1, 2001.x on 1.20.1).** Plugin `TccKubePlugin` via `kubejs.plugins.txt`:
  - `TCCEvents.orderPlaced` (cancellable; `event.cancel('reason')` refuses the order with that message), `TCCEvents.orderFinished`, `TCCEvents.orderCancelled`.
  - Binding `TCC`: `TCC.orders(server)`, `TCC.cancel(server, id)`.
  - Recipe schema `tomscreativecrafting:crafting_shapeless_keep_catalyst` (`result`, `ingredients`, `catalyst`).
  - These fire only while this mod runs the orders; with Tom's Applicable Energies installed, use its `TAEEvents`.
- **Logistics Ledger** rewritten step by step, with in-game pictures: connecting the storage, building each machine station, the Frogport way, reading the factory, and working with Pattern Providers.
- **Forge 1.20.1:** everything above, ported. Tom's Simple Storage 1.20.1 calls the interface block the Inventory Cable Connector; point its front at open air so it exposes the whole storage.

## Changed

- Stations no longer need a sender packager and chute: the sign-on-a-sender-packager station from the 1.2.0 development builds is gone.
- The older link (a packager against the interface with a Stock Link on it) still works.

## Fixed

- Packager requests a direct delivery handled are taken off Create's list, so Create does not repack the delivered items out of the machine.

## Notes for modpack makers

- Data: `tags/block(s)/link_hosts.json`, `tags/item(s)/guide_catalysts.json`, the Ledger recipe `recipe(s)/logistics_ledger.json` (type `tomscreativecrafting:crafting_shapeless_keep_catalyst`), and the advancements that open the book's Ordering entries.
- With Create: Factory Logistics installed, orders go through its generic request path; Interface Links do not take part, so link the storage with a packager and Stock Link there.
