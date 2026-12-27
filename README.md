# MONOLITH: World

The map of the MONOLITH server as a server-side Fabric mod for Minecraft 1.21.11 (`monolith_world`).
A looped world of 16384 x 16384 blocks: the lands of eight armies, nine peaceful capitals with helpers,
oil, refineries, raider bases, roads and bridges, and the Citadel of MONOLITH in the middle with its Sea Gate.

* `src/main/java/com/monolith/world/core` - the world itself, plain Java with no Minecraft in it: the land (`Geo`),
  the plan (`Plan`, `Layout`, `Roads`), the places (`sites/`). Everything is the same on every server, whatever the seed.
* `src/main/java/com/monolith/world` - what hands it to the game: the generator, the ring (`Wrap`), peace (`Peace`),
  gates that move (`Gates`), places coming to life (`Brain`), helpers (`Helpers`), `/mw` (`Cmd`).
* `tools/` - looking at the world without the game: `tools/run.sh MapView out/map.png 2048 grid names`,
  `tools/run.sh View cam out/x.png X Z up yaw pitch`, `tools/run.sh Sites x`, and the scripts of the server tests.
* `docs/INSTALL_ru.txt`, `docs/PLACES_ru.txt` - how to install it and where everything is (in Russian).

It uses the blocks, vehicles and garrisons of the main MONOLITH mod where that mod is installed, and plain blocks where it is not.
Players need nothing: the mod is only on the server.

Build machine: tags in the commit message choose the tests - `[server]` a dedicated server typed into from
`tools/server_test.txt`, `[join]` a player without the mod joining that server, `[play]` the real game looking at the world,
talking to the helpers and crossing the edge. The built jar and the test files are sealed into the release `dev-worldmap`.
