# AGENTS.md

BlockStorm's public fork of the Intave anticheat.

- **Upstream:** [intave/intave](https://github.com/intave/intave).
- **Default branch:** `master`.
- **Build:** `./gradlew build` (CI's JDK and Gradle toolchains, as in `.github/workflows/`).
- **Syncing from upstream:** a sync must keep this fork's `README.md` and this file; upstream's `README.md` must not
  replace ours.
- **README:** `README.md` is always kept up to date: a change that affects what it says (features, platforms,
  requirements, status, links) updates it in the same commit. It stays short and in the shared BlockStorm design.
  Tutorials, setup guides and references go to the GitHub wiki, not into the README.
- **License:** PolyForm Perimeter 1.0.0, see `LICENSE.md`. The fork stays under it.
- **`.gitignore`** ignores everything that is not listed: add new root files there.
