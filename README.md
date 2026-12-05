# Tom's Creative Crafting (NeoForge 1.21.1)

Order items from a [Tom's Simple Storage](https://modrinth.com/mod/toms-storage) terminal and have them crafted by machines, using the ingredients in your Tom's storage: with the mod's own **Pattern Provider**, or with [Create](https://modrinth.com/mod/create)'s factory gauges.

This is the **Minecraft 1.21.1 / NeoForge** version, on the `1.21.1` branch. The Forge 1.20.1 version is on the [`1.20.1` branch](../../tree/1.20.1).

## How to set it up

### With Pattern Providers (the simple way)

1. Put a **Pattern Provider** on your Tom's Inventory Cable (or next to the Inventory Connector) and face it at a machine: on top of a furnace, beside a basin, beside a 3x3 grid of mechanical crafters, or on a crafting table.
2. Right-click it and write patterns: *Processing* (ingredients in, results out) or *Crafting* (a crafting table recipe).
3. Turn on **Pull** to take results back out of the machine, or point the machine's output into the provider.

Everything the providers can make shows up in the terminal.

### With Create factory gauges

1. Put a Tom's **Inventory Interface** on your storage network (next to the Inventory Connector or on its cables).
2. Place a Create **Packager** against the interface and a **Stock Link** on the packager. Your Tom's storage is now part of that Create logistics network, so factory gauges can take ingredients from it.
3. Set up factory gauges on the same network as usual: a recipe, ingredient connections and an address. Route the finished items back to the packager on the interface, so they are unpacked into Tom's storage.

## Features

- **Pattern Provider:** a Tom's storage block that holds 9 patterns and fills the machine it faces straight from storage, the same way a Create packager unpacks (furnaces, basins, mechanical crafters and more). Facing a crafting table it crafts on the spot. *Pull* takes results back out; *Block* waits until the machine is empty. Patterns stay on the item when it is broken.
- **Craftables in the terminal:** everything a Pattern Provider or a factory gauge on the linked network can make shows up in Tom's Storage and Crafting Terminals. Items you have none of are dimmed and marked *Craft*. Items in stock get a small **+**.
- **Ordering:** click a craftable item (middle-click to order more of one you have), choose an amount and confirm. The order screen first shows what will be crafted, what is taken from storage and what is missing.
- **Sub-components:** if an ingredient is short and another pattern or gauge can make it, that runs first, across machines.
- **Orders list:** the factory-gauge button left of the terminal opens the orders of that network, with progress, the current status (missing items, packager busy, gauge not loaded, waiting for delivery), who ordered and a cancel button. All players on the network see the same list.
- **Gauges keep working:** their normal "keep in stock" targets still apply. Orders come on top.
- **Multiplayer and restarts:** orders are kept on the server and saved with the world.

- **Ponder scenes:** hold W over Tom's Inventory Interface or Inventory Connector, a Tom's terminal, or Create's factory gauge to see how the storage joins a Create network and how an order goes through the factory. They are grouped under the *Tom's Creative Crafting* Ponder tag.
- **Guide book:** the *Logistics Ledger* (Patchouli) explains the Pattern Provider, Tom's Simple Storage and Create logistics from the start for players new to either mod, then the setup and opens further entries as you link a terminal, place orders and finish them. Craft it from a book and a factory gauge, stock link, packager or Tom's terminal; that item stays in the crafting grid. The catalysts are the item tag `tomscreativecrafting:guide_catalysts`.

Server config `tomscreativecrafting-server.toml`: request interval, batches per request, batches in flight, crafting depth, largest order and orders per network.

## Requirements

- Minecraft 1.21.1 with NeoForge 21.1
- Create 6.0.10 or later 6.0.x
- Tom's Simple Storage 2.4 or later
- [Patchouli](https://modrinth.com/mod/patchouli), for the guide book

Works with [Create: Factory Logistics](https://modrinth.com/mod/create_factory_logistics). That mod replaces how packagers send requests, so when it is installed, orders go through its request path instead of Create's.

## Building

You need Java 21 or newer. Gradle downloads a matching JDK automatically if none is installed.

```sh
./gradlew build
```

The mod jar is written to `build/libs/`. `./gradlew runClient` starts a development client with the mod.

In a development world, `/tccshowcase` builds a labelled demo factory at the world origin: Pattern Providers on one cable feeding a furnace, a crafting table, 3x3 mechanical crafters and a mixer, with recipe chains across them. Run it again to rebuild it.

`./gradlew runGameTestServer` runs the automated tests: the terminal finding gauge recipes, a full order (ingredients leave Tom's storage, products come back), waiting for missing ingredients, sub-component planning and saving orders.

`./gradlew runGameTestServer -Pcfl=true` runs the same tests with Create: Factory Logistics installed.

## License

[MIT](LICENSE) © 2026 Travelboy22
