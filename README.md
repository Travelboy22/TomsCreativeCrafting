# Tom's Creative Crafting (NeoForge 1.21.1)

Order items from a [Tom's Simple Storage](https://modrinth.com/mod/toms-storage) terminal and let [Create](https://modrinth.com/mod/create)'s factory gauges craft them, using the ingredients in your Tom's storage.

This is the **Minecraft 1.21.1 / NeoForge** version, on the `1.21.1` branch. The Forge 1.20.1 version is on the [`1.20.1` branch](../../tree/1.20.1).

## How to set it up

1. Put a Tom's **Inventory Interface** on your storage network (next to the Inventory Connector or on its cables).
2. Place a Create **Stock Link** straight on the interface (an *Interface Link*). Your whole Tom's storage is now part of that Create logistics network, so factory gauges can take ingredients from it. No packager is needed for the link.
3. Set up factory gauges on the same network as usual: a recipe, ingredient connections and an address.
4. Get the items to each machine, Create's way, by address. Either:
   - put a **Packager with a sign** naming the address on the machine: orders for that address go straight from your storage into that packager (within 64 blocks), with no sender packager, chute or hopper; or
   - use **Frogports**: a Packager on any Inventory Interface of the storage packs orders whose address no sign has, a Frogport on it sends them along a chain conveyor, and the Frogport with that address drops them into the packager on the machine.
5. Send the finished items back into any Inventory Interface (a chute under a furnace, a crafter pointing into one).

No new blocks or recipes are needed. The older link, a Packager against the interface with the Stock Link on the packager, still works.

## Features

- **Craftables in the terminal:** everything a factory gauge on the linked network can make shows up in Tom's Storage and Crafting Terminals. Items you have none of are dimmed and marked *Craft*. Items in stock get a small **+**.
- **Ordering:** click a craftable item (middle-click to order more of one you have), choose an amount and confirm. The order screen first shows what will be crafted, what is taken from storage and what is missing.
- **Interface Links:** a Stock Link on a Tom's Inventory Interface links the whole storage. Ingredients go straight into the packager whose sign has the order's address, or out through a packager on the storage (for example under a Frogport) when no sign has it. Items arriving in the storage settle Create's promises like a packager's inventory.
- **Sub-components:** if an ingredient is short and another gauge can make it, that gauge crafts it first.
- **Orders list:** the factory-gauge button left of the terminal opens the orders of that network, with progress, the current status (missing items, packager busy, gauge not loaded, waiting for delivery), who ordered and a cancel button. All players on the network see the same list.
- **Gauges keep working:** their normal "keep in stock" targets still apply. Orders come on top.
- **Multiplayer and restarts:** orders are kept on the server and saved with the world.

- **Ponder scenes:** hold W over Tom's Inventory Interface or Inventory Connector, a Tom's terminal, or Create's factory gauge to see how the storage joins a Create network and how an order goes through the factory. They are grouped under the *Tom's Creative Crafting* Ponder tag.
- **Guide book:** the *Logistics Ledger* (Patchouli) explains Tom's Simple Storage and Create logistics from the start for players new to either mod, then the setup and opens further entries as you link a terminal, place orders and finish them. Craft it from a book and a factory gauge, stock link, packager or Tom's terminal; that item stays in the crafting grid. The catalysts are the item tag `tomscreativecrafting:guide_catalysts`.

Server config `tomscreativecrafting-server.toml`: request interval, batches per request, batches in flight, crafting depth, largest order and orders per network.

## Requirements

- Minecraft 1.21.1 with NeoForge 21.1
- Create 6.0.10 or later 6.0.x
- Tom's Simple Storage 2.4 or later
- [Patchouli](https://modrinth.com/mod/patchouli), for the guide book

Works with **Tom's Applicable Energies** (a Pattern Provider for Tom's Simple Storage). With both installed, that mod runs the terminal's orders and the factory gauges join it: one list, one order screen, and patterns and gauges can use each other's results.

Works with [Create: Factory Logistics](https://modrinth.com/mod/create_factory_logistics). That mod replaces how packagers send requests, so when it is installed, orders go through its request path instead of Create's. Interface Links do not take part in that path: with Factory Logistics, link the storage with a Packager and a Stock Link on it.

## Building

You need Java 21 or newer. Gradle downloads a matching JDK automatically if none is installed.

```sh
./gradlew build
```

The mod jar is written to `build/libs/`. `./gradlew runClient` starts a development client with the mod.

In a development world, `/tccshowcase` builds a labelled demo factory at the world origin: an Interface Link; a furnace, 3x3 mechanical crafters and a mixer fed straight from storage through signed packagers; and a blast furnace fed the Frogport way along a chain conveyor, with recipe chains across them. Run it again to rebuild it.

`./gradlew runGameTestServer` runs the automated tests: the terminal finding gauge recipes, a full order (ingredients leave Tom's storage, products come back), waiting for missing ingredients, sub-component planning and saving orders.

`./gradlew runGameTestServer -Pcfl=true` runs the same tests with Create: Factory Logistics installed.

## License

[MIT](LICENSE) © 2026 Travelboy22
