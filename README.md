# Tom's Creative Crafting (Forge 1.20.1)

Order items from a [Tom's Simple Storage](https://modrinth.com/mod/toms-storage) terminal and let [Create](https://modrinth.com/mod/create)'s factory gauges craft them, using the ingredients in your Tom's storage.

This is the **Minecraft 1.20.1 / Forge** version, on the `1.20.1` branch. The NeoForge 1.21.1 version is on the [`1.21.1` branch](../../tree/1.21.1).

## How to set it up

1. Put a Tom's **Inventory Cable Connector** on your storage network's cables, facing away from where the packager will go (for example into the air). A cable connector exposes the whole storage network to the blocks around it.
2. Place a Create **Packager** against the cable connector (not on the side it faces) and a **Stock Link** on the packager. Your Tom's storage is now part of that Create logistics network, so factory gauges can take ingredients from it.
3. Set up factory gauges on the same network as usual: a recipe, ingredient connections and an address. Route the finished items back into Tom's storage, for example to the packager on the cable connector or a hopper into another cable connector.

No new blocks or recipes are needed.

## Features

- **Craftables in the terminal:** everything a factory gauge on the linked network can make shows up in Tom's Storage and Crafting Terminals. Items you have none of are dimmed and marked *Craft*. Items in stock get a small **+**.
- **Ordering:** click a craftable item (Ctrl-click if it is in stock), choose an amount and confirm. The order screen first shows what will be crafted, what is taken from storage and what is missing.
- **Sub-components:** if an ingredient is short and another gauge can make it, that gauge crafts it first.
- **Orders list:** the factory-gauge button left of the terminal opens the orders of that network, with progress, the current status (missing items, packager busy, gauge not loaded, waiting for delivery), who ordered and a cancel button. All players on the network see the same list.
- **Gauges keep working:** their normal "keep in stock" targets still apply. Orders come on top.
- **Multiplayer and restarts:** orders are kept on the server and saved with the world.

- **Ponder scenes:** hold W over Tom's Inventory Cable Connector or Inventory Connector, a Tom's terminal, or Create's factory gauge to see how the storage joins a Create network and how an order goes through the factory. They are grouped under the *Tom's Creative Crafting* Ponder tag.
- **Guide book:** the *Logistics Ledger* (Patchouli) explains Tom's Simple Storage and Create logistics from the start for players new to either mod, then the setup and opens further entries as you link a terminal, place orders and finish them. Craft it from a book and a factory gauge, stock link, packager or Tom's terminal; that item stays in the crafting grid. The catalysts are the item tag `tomscreativecrafting:guide_catalysts`.

Server config `tomscreativecrafting-server.toml`: request interval, batches per request, batches in flight, crafting depth, largest order and orders per network.

## Requirements

- Minecraft 1.20.1 with Forge 47
- Create 6.0.8 or later 6.0.x
- Tom's Simple Storage 1.7 or later
- [Patchouli](https://modrinth.com/mod/patchouli), for the guide book

Works with [Create: Factory Logistics](https://modrinth.com/mod/create_factory_logistics). That mod replaces how packagers send requests, so when it is installed, orders go through its request path instead of Create's.

## Building

You need Java 17 or newer. Gradle downloads a matching JDK automatically if none is installed.

```sh
./gradlew build
```

The mod jar is written to `build/libs/`. `./gradlew runClient` starts a development client with the mod.

`./gradlew runGameTestServer` runs the automated tests: the terminal finding gauge recipes, a full order (ingredients leave Tom's storage, products come back), waiting for missing ingredients, sub-component planning and saving orders.

`./gradlew runGameTestServer -Pcfl=true` runs the same tests with Create: Factory Logistics installed.

## License

[MIT](LICENSE) © 2026 Travelboy22
