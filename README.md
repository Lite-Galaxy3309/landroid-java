# Landroid Java

A **Java 8+ desktop reimplementation** of the *Landroid* Easter egg game from Android's
`com.android.egg` package. It uses only the JDK: Swing for the window, Java2D for rendering,
and no third-party runtime dependencies.

The game is the small space simulator hidden in Android 15/16/17: fly a spacecraft, explore
planets, orbit stars, land, and let the autopilot do the flying. This project focuses on the
simulation and HUD shown by the game, with a desktop-friendly mouse/touch interface.

> This is an unofficial, community project. It is not affiliated with or endorsed by Google.
> Android is a trademark of Google LLC.

## Status

| Mode | Selection | Typical result for 2026-12-29 |
|---|---|---|
| **Default / classic** | no option, or `--classic` | Android 16 tables: `Zombiegingerbread Sigma`, **10 planets** |
| Android 15 | `--version=15` | Old tables, no AUTO button |
| Android 17 reference | `--version=17` | `Zebraball#4375`, **1 planet** for this seed |

The default is the multi-planet Android 15/16 behavior. Android 17 changed the `Namer`
tables, so the same daily seed produces a different universe; that mode is retained for
comparison with the Android 17 game.

## Features

- Exact Kotlin `XorWowRandom` port, including `nextBits`, rejection-sampled `nextInt`,
  `nextFloat`, and the standard-library `Bag`/shuffle behavior.
- Android 15/16 and Android 17 naming tables, planet descriptions, atmospheres, flora,
  fauna, and landing activities.
- Position-based physics: Keplerian orbits, gravity, thrust, speed limit, collisions,
  landing constraints, launch MECO, particles, and the ship's breadcrumb trail.
- Autopilot state machine: `SELECTING...`, `CHASING`, `APPROACHING`, `LANDING`, `LANDED`,
  `LAUNCHING`.
- HUD with star catalog, explored-body data, `AUTO`, `ALT`, `LND/JOB`, `THR`, `POS`, `VEL`.
- Portrait and true wide/landscape layouts following AOSP's `maxWidth > maxHeight` branch.
- Responsive HUD sizing for windowed and fullscreen desktop use; `--ui-scale` override.
- Bundled AOSP `DroidSansMono.ttf`; no system font dependency.

## Requirements

- **Runtime:** Java 8 or newer.
- **Build:** JDK 8 or newer and Maven 3.6+.

The produced jar targets Java 8 bytecode (class file major version 52).

## Build

```bash
mvn clean package
```

Windows users can also run:

```bat
build.bat
```

The artifact is `target/landroid.jar`.

## Run

```bash
java -jar target/landroid.jar
```

Default behavior:

- Android 16 classic tables (multi-planet).
- HUD/touch sizing follows the desktop window.
- On a landscape desktop the launch window uses the landscape layout; `L` rotates it.
- On a portrait desktop the window starts in portrait.

Useful launchers:

```bat
run.bat
run-classic.bat
run-android17.bat
run-landscape.bat
```

On Unix-like systems:

```bash
./run.sh
```

## Controls

| Input | Action |
|---|---|
| Drag anywhere | Flight stick: direction is heading, distance is thrust |
| `AUTO` button / `A` | Toggle autopilot and dynamic zoom |
| `Z` | Toggle dynamic zoom |
| `L` | Rotate portrait/landscape layout |
| `F11` | Fullscreen / restore |
| Mouse wheel | Not used by the original game; camera zoom is automatic |

### Touchscreens

Single-pointer touch works through the platform's mouse compatibility layer:

- one-finger drag = flight stick;
- tap `AUTO` = toggle autopilot;
- the full window is the joystick area.

Two-finger pinch/rotate and simultaneous multi-touch (for example joystick + AUTO) are not
exposed by standard AWT. Supporting those requires a native pointer layer (JNA/Win32
`WM_POINTER`) or JavaFX touch events.

## Command line

```text
--version=15|16|17   Android logic/tables (default 16)
--classic            Explicit Android 16 classic mode (default)
--date=YYYY-MM-DD    Daily seed (default: today)
--seed=N             Explicit universe seed
--landscape          Start landscape
--portrait           Start portrait
--width=N --height=N Explicit logical canvas size
--ui-scale=F         HUD size override; default auto (~22 px physical text)
--fullscreen         Start fullscreen
--autopilot          Start with AUTO engaged
--screenshot=FILE    Render a PNG without opening a window
--frames=N           Simulation frames before --screenshot
--flag               Enable the landing-flag feature flag
--dump               Print HUD/state text
--selftest           Verify the reference universes
```

### Reference seed

For the daily seed `2026-12-29` (`20261129`):

```text
Default classic:
  STAR: Zombiegingerbread Sigma (16-61129)
  CLASS: A
  RADIUS: 3305
  MASS: 5.67e+10
  BODIES: 0 / 10

Android 17:
  STAR: Zebraball#4375 (17-61129)
  CLASS: G
  RADIUS: 4811
  MASS: 1.75e+11
  BODIES: 0 / 1
```

Verify both:

```bash
java -jar target/landroid.jar --selftest --date=2026-12-29
java -jar target/landroid.jar --selftest --version=17 --date=2026-12-29
```

## Scope and known differences

Implemented: the Landroid simulator itself — universe generation, physics, autopilot,
landing, HUD, portrait/landscape layouts, Android 15/16/17 naming behavior.

Not implemented:

- Android 17's entry sequence (17-star constellation puzzle, Planet 17 hold/warp animation).
- Android system status bar, navigation bar, notifications, vibration, foldable hinge layout.
- Android `DreamService`/wallpaper integration (the desktop build uses a normal window).
- Multi-touch pinch/rotate gestures.

The original Landroid game has no audio, so this project does not add any.

## Project layout

```text
src/main/java/com/android/egg/landroid/
  KotlinRandom.java  Bag.java  RandomTable.java  Namer.java
  NamerData.java  Namer15Data.java  Vec2.java
  Physics/entity classes, Universe, Planet, Star, Spacecraft, Autopilot,
  Landing, Spark, Track, Palette
src/main/java/com/android/egg/landroid/desktop/
  Main.java  Options.java  GamePanel.java  Renderer.java  Hud.java  Fonts.java
src/main/resources/fonts/DroidSansMono.ttf
pom.xml  build.bat  run*.bat  verify.bat
```

## References and attribution

This is an **independent Java/Swing implementation**, not a fork of AOSP or of
[landroid-web](https://github.com/lll69/landroid-web). The TypeScript browser project is a
different codebase and is not vendored here. This repository reimplements the behavior in
Java and derives its game data from the Apache-2.0-licensed Android sources below.

- **Android Open Source Project — `frameworks/base/packages/EasterEgg`**
  <https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/packages/EasterEgg>
  The original game constants, physics, naming data, HUD strings, SVG ship shape, and
  `DroidSansMono.ttf`. Licensed under Apache-2.0.
- **lll69/landroid-web** — <https://github.com/lll69/landroid-web>
  Browser port of the Android 14/15/16/17 Easter eggs. Used as a cross-reference for the
  Android 17 `Namer` tables, rendering details, and behavior checks. Apache-2.0.
- **ariefenv-hash/android17-easter-egg-web** —
  <https://github.com/ariefenv-hash/android17-easter-egg-web>
  Additional Android 17 community reference consulted during verification.
- **Kotlin standard library** — <https://github.com/JetBrains/kotlin>
  Reference for the `XorWowRandom` and collection-shuffle behavior reimplemented in Java.
  Apache-2.0.

If you want the browser version rather than a Java desktop port, use
[landroid-web](https://github.com/lll69/landroid-web).

## License

Apache License 2.0. See [LICENSE](LICENSE) and [NOTICE](NOTICE).

Android, Google, and the Android robot are trademarks of Google LLC. This project is an
unofficial fan/study implementation.
