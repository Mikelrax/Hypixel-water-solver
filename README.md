# MWaterSolver

MWaterSolver is a Fabric client-side mod for Minecraft that implements the classic Hypixel Skyblock dungeon "water solver". The mod detects and solves the water puzzle used in Hypixel dungeons by providing correct timers and the optimal switch order to complete the puzzle reliably.

Key facts

- **Mod ID:** mwatersolver
- **Target Minecraft:** 1.21.10 (see `fabric.mod.json` for template values)
- **Environment:** client (Fabric)
- **Entry points:** `dev.mikelrax.mwatersolver.Mwatersolver` (main), `dev.mikelrax.mwatersolver.client.MwatersolverClient` (client)
- **Dependencies:** Fabric Loader, Fabric API, Fabric Language Kotlin, `hypixel-mod-api` (>= 1.0.1)

Features

- Detects the water puzzle layout used in Hypixel Skyblock dungeons.
- Computes and displays the optimal switch order and timers to solve the puzzle.
- Client-side only: no server changes required.

Requirements

- Minecraft 1.21.10 (or the version that matches the `${minecraft_version}` used during build)
- Fabric Loader compatible with the project's `gradle.properties` settings
- Fabric API and Fabric Language Kotlin installed for the target client
- `hypixel-mod-api` (the mod depends on it at runtime)

Building from source

Prerequisites: JDK 17+ and the included Gradle wrapper.

Windows (build):

```powershell
.\gradlew.bat build
```

macOS / Linux (build):

```bash
./gradlew build
```

After a successful build the mod JAR(s) will be in `build/libs/`.

Run the mod in the development environment

Use the Fabric Gradle run task to start a dev client with the mod loaded:

```powershell
.\gradlew.bat runClient
```

Installation (release build)

1. Build the mod or download a release JAR.
2. Install Fabric Loader and Fabric API for the matching Minecraft version.
3. Place the built `MWaterSolver-<version>.jar` into the `mods/` folder of your Minecraft instance.
4. Start Minecraft with the Fabric profile.

Usage

- The mod provides in-game indicators for the water puzzle (timers and recommended switch order). Specific HUD controls and keybinds (if any) are available in the client settings or in-game mod options.

Contributing

- Contributions are welcome. Open an issue for bugs or feature requests and submit PRs against the `main` branch.
- Follow the project's code style and build with the provided Gradle wrapper.

License

- See `LICENSE.txt` in the repository root. `fabric.mod.json` currently lists the license as `All-Rights-Reserved`.

Credits

- Author: the repository owner (see project metadata)
- Uses `hypixel-mod-api` for Hypixel Skyblock integrations.

Contact

- If you want the README expanded with screenshots, example runs, or CI instructions, tell me which area to focus on.
