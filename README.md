<p align="center">
  <picture><img src="https://raw.githubusercontent.com/blockstormhu/.github/main/profile/assets/hero.svg" width="100%" alt="BlockStorm"></picture>
</p>

<h1 align="center">Intave</h1>

<p align="center">
  A server-side anticheat for Minecraft servers.
</p>

<p align="center">
  <a href="https://openjdk.org/"><img src="https://raw.githubusercontent.com/blockstormhu/.github/main/profile/assets/badges/java.svg" height="24" alt="Java"></a>
  <a href="https://papermc.io/software/paper"><img src="https://raw.githubusercontent.com/blockstormhu/.github/main/profile/assets/badges/paper.svg" height="24" alt="Paper"></a>
  <a href="https://papermc.io/software/folia"><img src="https://raw.githubusercontent.com/blockstormhu/.github/main/profile/assets/badges/folia.svg" height="24" alt="Folia"></a>
  <a href="https://gradle.org/"><img src="https://raw.githubusercontent.com/blockstormhu/.github/main/profile/assets/badges/gradle.svg" height="24" alt="Gradle"></a>
</p>

Intave is an anticheat plugin for Minecraft servers, in development since 2016 and made by the Intave team. It is for
server owners who want to stop cheating players. This repository is BlockStorm's public fork of it.

> BlockStorm's fork of [intave/intave](https://github.com/intave/intave). `master` is at upstream commit
> [`86ac45e`](https://github.com/intave/intave/commit/86ac45e2f) with one change of our own (2026-12-28): `Intave.jar` accepts
> the libraries it downloads only with the checksums fixed at build time. Intave is still developed upstream.

## Features

| Feature | What it does |
| --- | --- |
| Movement simulation | Replays the client's movement physics, for movement from 1.8 to 26.4, and is tested on every build |
| Latency compensation | Double compensation, so a late acknowledgment does not cause false positives |
| Heuristics | Unnatural aiming, suspicious block placement and automated inventory actions |
| Cloud detection | Optional paid service of the Intave team; the other checks work without it |

## Requirements

| What | Notes |
| --- | --- |
| Server | Spigot, Paper or Folia and their forks, 1.8 to 26.4; support per client version differs |
| ProtocolLib | Required; downloaded on first start if missing |
| Jar | This fork has no releases; build it with `./gradlew build` |
| Internet | `Intave.jar` downloads its libraries once from Maven Central (`repo1.maven.org`) and `repo.viaversion.com`, which see the IP address of your server; only files with the SHA-256 checksums in the jar are used. `Intave-bundled.jar` has them inside |

## Documentation

| Page | What is in it |
| --- | --- |
| [Wiki](https://github.com/blockstormhu/mc-intave-fork/wiki) | Start page |
| [Installation](https://github.com/blockstormhu/mc-intave-fork/wiki/Installation) | Requirements and first start |
| [Building from Source](https://github.com/blockstormhu/mc-intave-fork/wiki/Building-from-Source) | Build commands |
| [Configuration](https://github.com/blockstormhu/mc-intave-fork/wiki/Configuration) | `config.yml` and `advanced.yml` |
| [Commands and Permissions](https://github.com/blockstormhu/mc-intave-fork/wiki/Commands-and-Permissions) | The `/intave` commands |
| [Original README](https://github.com/blockstormhu/mc-intave-fork/wiki/Original-README) | Upstream's README, with downloads and the version table |
| [Upstream documentation](https://docs.intave.ac/) | Guides and the list of checks |
| [Contributing](docs/CONTRIBUTING.md) | Upstream's guidelines |
| [Project structure](docs/STRUCTURE.md) | Overview of the code |
| [Cheatsheet](docs/CHEATSHEET.md) | Finding your way in the code |
| [Block system](docs/BLOCK_SYSTEM.md) | How blocks are handled |
| [AGENTS.md](AGENTS.md) | Branch, build and rules for working on the fork |

## License

[PolyForm Perimeter License 1.0.0](LICENSE.md). Intave is source-available, not open source: you may use and change it,
also on commercial servers, but not offer a product that competes with it, and anyone who gets a copy must also get the
license terms. This fork is under the same license. Third-party libraries have their own licenses.
