# Tom's Creative Crafting (Forge 1.20.1)

Order items from a [Tom's Simple Storage](https://modrinth.com/mod/toms-storage) terminal and let [Create](https://modrinth.com/mod/create)'s factory gauges craft them, with the ingredients in your Tom's storage.

This is the **Minecraft 1.20.1 / Forge** version, on the `1.20.1` branch. The NeoForge 1.21.1 version is on the [`1.21.1` branch](../../tree/1.21.1).

## What it does

Tom's Simple Storage keeps your items in one big storage with terminals. Create's factory gauges know how to make things and send for their ingredients by address. This mod joins the two:

- Everything a factory gauge on the linked network can make shows up in the terminal, marked *Craft*.
- Click it, choose an amount and order. The gauges send for the ingredients, your machines make the item, and it comes back into storage.
- If an ingredient is short and another gauge makes it, that part is made first, as deep as your recipes go.

## How to set it up

1. Put a Tom's **Inventory Cable Connector** on your storage network (on the cables from your Inventory Connector).
   On 1.20.1 point the cable connector's front at open air or a plain block, not at a chest or machine: facing nothing, it shows the whole storage.

2. Place a Create **Stock Link** straight on it (an *Interface Link*). Your whole storage is now part of that Create logistics network. No packager is needed for the link.
3. Set up factory gauges on the same network as usual: a recipe, ingredient connections and an address.
4. Get the items to each machine by address, the Create way. Either:
   - put a **Packager with a sign** naming the address on the machine: orders go straight from storage into that packager (within 64 blocks), with no sender, chute or hopper; or
   - use **Frogports**: a Packager on any Inventory Cable Connector of the storage packs orders whose address no sign has, a Frogport on it sends them along a chain conveyor, and the Frogport with that address drops them into the packager on the machine.
5. Send the results back into any Inventory Cable Connector of the storage: a chute under a furnace, a crafter pointing into it, a basin pouring into a chute above it.

The older link, a Packager against the Inventory Cable Connector with the Stock Link on the packager, still works.

## Features

- **Craftables in the terminal:** Tom's Storage and Crafting Terminals list what the gauges can make. Items you have none of are dimmed and marked *Craft*; items in stock get a small **+**.
- **Ordering:** click a craftable item (middle-click to order more of one you have), choose an amount and confirm. The order screen shows what will be crafted, what is taken from storage and what is missing.
- **Interface Links:** a Stock Link on a storage block links the whole storage. Ingredients go straight into the packager whose sign has the order's address, or out through a packager on the storage (for example under a Frogport) when no sign has it. Items arriving in storage settle Create's promises like a packager's inventory would.
- **Sub-components:** missing parts are made by their own gauges first.
- **Orders list:** the button left of the terminal opens the orders of the network: progress, status (missing items, machine busy, waiting for delivery), who ordered, and a cancel button. Long statuses show in full on hover.
- **Gauges keep working:** their own "keep in stock" targets still apply; orders come on top.
- **Multiplayer and restarts:** orders live on the server and are saved with the world.
- **Ponder scenes** for Tom's Inventory Cable Connector, Inventory Connector, terminals and Create's factory gauge, under the *Tom's Creative Crafting* Ponder tag.
- **Guide book:** the *Logistics Ledger* (Patchouli) explains Tom's Simple Storage and Create logistics from the start, then every setup step with pictures. Entries about ordering open up as you link a terminal and place orders.

## Blocks, items and recipes

This mod adds no blocks or items of its own. It works with Tom's Simple Storage and Create blocks.

- **Logistics Ledger:** shapeless, a Book plus any item in the tag `tomscreativecrafting:guide_catalysts` (factory gauge, stock link, packager, Tom's terminals). The catalyst stays in the crafting grid.

## For modpack makers

### Config

`config/tomscreativecrafting-server.toml` (per world, synced to clients):

| Option | Default | Range | What it does |
|---|---|---|---|
| `orders.requestInterval` | 20 | 5 to 1200 | Ticks between ingredient requests for one step of an order |
| `orders.maxBatchesPerRequest` | 8 | 1 to 64 | Most batches sent in one request (crafter arrangements always send one) |
| `orders.maxBatchesInFlight` | 16 | 1 to 256 | Most batches of one step on their way before their output arrives |
| `orders.maxCraftingDepth` | 16 | 1 to 64 | Levels of sub-components an order may make |
| `orders.maxOrderAmount` | 10000 | 1 to 1000000 | Largest amount ordered at once |
| `orders.maxOrdersPerNetwork` | 32 | 1 to 1000 | Most running orders per Create network |
| `orders.keepFinishedTicks` | 6000 | 0 to 720000 | Ticks a finished or cancelled order stays in the list |
| `links.interfaceLinks` | true | | A Stock Link on a block in `link_hosts` links that storage |
| `links.directDelivery` | true | | Orders go straight into the packager with the matching sign |
| `links.directRange` | 64 | 1 to 4096 | Blocks between the Interface Link and a signed packager |
| `links.deliveryTimeoutTicks` | 6000 | 20 to 720000 | How long a direct delivery waits for room in its machine |
| `links.arrivalCheckInterval` | 20 | 1 to 1200 | Ticks between checks of a linked storage for arrived items |

`config/tomscreativecrafting-client.toml`: `terminal.showCraftables` (true) and `terminal.showOrdersButton` (true).

### Data files

| File | What it is |
|---|---|
| `data/tomscreativecrafting/tags/blocks/link_hosts.json` | Block tag `tomscreativecrafting:link_hosts`: blocks a Stock Link turns into a storage link. Default: `toms_storage:ts.inventory_cable_connector`. Any block with an item handler works. |
| `data/tomscreativecrafting/tags/items/guide_catalysts.json` | Item tag `tomscreativecrafting:guide_catalysts`: items that craft the Logistics Ledger with a Book and stay in the grid. |
| `data/tomscreativecrafting/recipes/logistics_ledger.json` | The Ledger recipe, type `tomscreativecrafting:crafting_shapeless_keep_catalyst` (`ingredients`, `catalyst`, `result`). |
| `data/tomscreativecrafting/advancement*/` | The advancements that open the book's Ordering entries. |

### KubeJS (optional)

With KubeJS 2001.x (with Rhino and Architectury) installed, server scripts get:

- `TCCEvents.orderPlaced(event)`: before an order is accepted. `event.item`, `event.amount`, `event.player`, `event.playerName`, `event.server`. `event.cancel('reason')` refuses it with that message.
- `TCCEvents.orderFinished(event)` and `TCCEvents.orderCancelled(event)`: `event.id`, `event.item`, `event.amount`, `event.delivered`, `event.steps`, `event.player`, `event.server`.
- `TCC.orders(server)`: every order as `{id, item, amount, delivered, player, state}`. `TCC.cancel(server, id)` cancels one.
- A recipe schema: `event.recipes.tomscreativecrafting.crafting_shapeless_keep_catalyst(result, ingredients, catalyst)`.

```js
TCCEvents.orderPlaced(event => {
  if (event.amount > 256) event.cancel('Order 256 at most')
})
TCCEvents.orderFinished(event => {
  if (event.player) event.player.tell(`Your ${event.amount} ${event.item.hoverName.string} are ready`)
})
ServerEvents.recipes(event => {
  event.recipes.tomscreativecrafting.crafting_shapeless_keep_catalyst(
    Item.of('patchouli:guide_book', '{"patchouli:book":"tomscreativecrafting:logistics_ledger"}'),
    ['minecraft:book', 'create:stock_link'], 'create:stock_link')
})
```

When Tom's Applicable Energies is installed it runs the orders, so its `TAEEvents` fire instead of these.

## Compatibility

- **Tom's Applicable Energies** (Pattern Providers for Tom's Simple Storage): with both installed, that mod runs the terminal's orders and the factory gauges join it: one list, one order screen, and patterns and gauges can use each other's results.
- **[Create: Factory Logistics](https://modrinth.com/mod/create_factory_logistics):** that mod replaces how packagers send requests, so orders go through its request path. Interface Links do not take part in it: link the storage with a Packager and a Stock Link on it instead.

## Requirements

| | |
|---|---|
| Minecraft | 1.20.1 |
| Loader | Forge 47.4 (1.20.1) |
| [Create](https://modrinth.com/mod/create) | 6.0.8 or later 6.0.x |
| [Tom's Simple Storage](https://modrinth.com/mod/toms-storage) | 1.7 or later |
| [Patchouli](https://modrinth.com/mod/patchouli) | required, for the guide book |
| Tom's Applicable Energies, KubeJS | optional |

## Building from source

Java 21 runs Gradle; the mod is compiled for Java 17 (Gradle fetches it).

```
./gradlew build
```

The jar is in `build/libs`. `libs/` holds the API jar of Tom's Applicable Energies (built by that project's `apiJar` task), used only at compile time. Dev runs: `./gradlew runClient`; game tests: `./gradlew runGameTestServer` (add `-Pkubejs=true` to test the KubeJS hooks with the script in `src/gametest/kubejs`, `-Pcfl=true` for Create: Factory Logistics). In a dev world `/tccshowcase` builds a labelled demo factory, and `/tccshowcase all` the combined world with Tom's Applicable Energies.

## Branches

- `1.21.1`: NeoForge 1.21.1
- `1.20.1`: Forge 1.20.1

## License

MIT. Made by Travelboy22.
