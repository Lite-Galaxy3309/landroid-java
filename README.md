# Landroid Java

**A Java 8+ desktop implementation of the Landroid Easter egg from Android.**

Landroid Java recreates the space-flight simulator hidden in Android 15/16/17 using only the
JDK: Swing for the application window, Java2D for rendering, and no third-party runtime
dependencies. It provides the complete game loop, planetary simulation, autopilot, landing,
HUD, and adaptive portrait/landscape layouts.

- **Version:** 1.0.0
- **Runtime:** Java 8 or newer
- **Build:** JDK 8+ and Maven 3.6+
- **License:** Apache License 2.0
- **Default edition:** Android 16 classic tables (multi-planet)

> Landroid Java is an independent community project. It is not affiliated with or endorsed
> by Google. Android is a trademark of Google LLC.

## Overview

The Android Easter egg contains a small, procedurally generated space simulator. The player
pilots a spacecraft through a star system, explores planets, lands on their surfaces, and can
delegate navigation to an autopilot. Landroid Java reproduces that simulator as a desktop
application while preserving the original physics, naming behavior, visual language, and HUD.

The application opens directly into the game. It does not emulate Android system UI or the
Android settings entry sequence.

## Editions

Landroid Java ships with the naming and universe-generation behavior of three Android
releases:

| Edition | Selection | Character |
|---|---|---|
| Android 16 classic | default, or `--classic` | Multi-planet systems; recommended default |
| Android 15 | `--version=15` | Old naming tables; no AUTO control |
| Android 17 reference | `--version=17` | Android 17 naming tables and HUD behavior |

Android 17 revised the `Namer` tables. As a result, the same daily seed can produce a
different star system — including a different planet count — in Android 16 and Android 17.
The edition option lets you choose the behavior deliberately.

## Features

- Exact Java port of Kotlin's `XorWowRandom`, including rejection-sampled bounded integers,
  seeded float generation, and Kotlin collection-shuffle behavior.
- Android 15/16/17 naming tables for stars, planets, atmospheres, life, and landing activities.
- Position-based physics with Keplerian orbits, gravity, thrust, speed limits, collisions,
  landing constraints, launch MECO, particle effects, and breadcrumb trails.
- Autopilot state machine covering target selection, pursuit, approach, descent, landing,
  sightseeing, and launch.
- HUD with star catalog, explored-body records, `AUTO`, altitude, landing/job text, thrust,
  position, and velocity.
- AOSP-derived visual layout: procedural star polygons, orbit lines, gravity rings, ship
  silhouette, landing legs, exhaust rings, and monospace console styling.
- Portrait and landscape layouts selected from the window aspect ratio.
- Responsive HUD sizing for windowed, fullscreen, and high-DPI displays.
- Bundled `DroidSansMono.ttf` so the console does not depend on system fonts.
- Single-pointer touch support through the platform's mouse compatibility layer.

## Requirements

### Runtime

- Java 8 or newer.
- A desktop environment with Swing support.

### Build

- JDK 8 or newer.
- Maven 3.6 or newer.

The build produces Java 8 bytecode (class file major version 52), so the same jar runs on
Java 8, 11, 17, 21, 25, and later.

## Installation

Clone the repository and build the jar:

```bash
git clone https://github.com/Lite-Galaxy3309/landroid-java.git
cd landroid-java
mvn clean package
```

The artifact is written to `target/landroid.jar`.

On Windows, the included build script can also be used:

```bat
build.bat
```

The `run.bat` and `run.sh` launchers detect a missing `target/landroid.jar` and build it
automatically before starting the application. A JDK 8+ must be available through
`JAVA_HOME` or the system `PATH`.

## Usage

Start the application:

```bash
java -jar target/landroid.jar
```

Convenience launchers are included for common modes:

```text
run.bat            Default edition
run-classic.bat    Android 16 classic edition
run-android17.bat  Android 17 reference edition
run-landscape.bat  Landscape orientation
```

Unix-like systems can use:

```bash
./run.sh
```

## Controls

| Input | Action |
|---|---|
| Drag anywhere in the play area | Flight stick: heading and thrust |
| `AUTO` button | Toggle autopilot and dynamic zoom |
| `A` | Toggle autopilot |
| `Z` | Toggle dynamic zoom |
| `L` | Rotate between portrait and landscape layouts |
| `F11` | Enter or leave fullscreen |
| `Esc` | Close the application (window manager default) |

### Touch input

Single-pointer touch input is supported on systems where the platform exposes touch as
mouse events:

- One-finger drag controls the flight stick.
- Tapping `AUTO` toggles the autopilot.
- The entire play area is available as a joystick surface.

Multi-touch gestures are not supported by standard AWT. Pinch-to-zoom, rotation gestures, or
simultaneous joystick and button input require a native pointer integration layer.

## Configuration

Landroid Java can be configured from the command line.

| Option | Description |
|---|---|
| `--version=15\|16\|17` | Select the Android edition (default `16`) |
| `--classic` | Select the Android 16 classic edition |
| `--date=YYYY-MM-DD` | Generate the universe for a daily seed |
| `--seed=N` | Use an explicit universe seed |
| `--landscape` | Start in landscape orientation |
| `--portrait` | Start in portrait orientation |
| `--width=N --height=N` | Set an explicit logical canvas size |
| `--density=F` | Set the Android density used for layout (default `3.5`) |
| `--scale=F` | Set the initial window scale (default `0.42`) |
| `--ui-scale=F` | Override the automatic HUD scale |
| `--fullscreen` | Start in fullscreen |
| `--autopilot` | Start with the autopilot engaged |
| `--flag` | Enable the landing-flag feature flag |
| `--safe-left/right/top/bottom=F` | Add HUD safe-area insets |
| `--help` | Print command-line help |

Examples:

```bash
# Android 17 edition
java -jar target/landroid.jar --version=17

# Landscape at a specific daily date
java -jar target/landroid.jar --date=2026-12-29 --landscape

# Larger HUD on a high-resolution display
java -jar target/landroid.jar --ui-scale=1.15

# Start fullscreen with autopilot active
java -jar target/landroid.jar --fullscreen --autopilot
```

## Architecture

```text
src/main/java/com/android/egg/landroid/
  Simulation core
    KotlinRandom, Bag, RandomTable
    Vec2, Body, Simulator, Container
    Universe, Planet, Star, Spacecraft
    Autopilot, Landing, Spark, Track
    Namer, NamerData, Namer15Data, Palette

  Desktop application
    Main, Options
    GamePanel, Renderer, Hud, Fonts

src/main/resources/fonts/DroidSansMono.ttf
```

The project is a single Maven module. The published tree contains production source,
resources, build scripts, documentation, and license files only. Development verification
utilities and reference checkouts are intentionally excluded from the distribution.

## Compatibility notes

- The Android 17 entry sequence (constellation puzzle and warp animation) is outside the
  scope of this desktop game implementation.
- Android system components such as the status bar, navigation bar, notifications, vibration,
  and foldable-device hinge handling are not reproduced.
- Multi-touch gestures are not available through standard AWT.
- The original Landroid simulator has no audio, and this implementation does not add any.
- The application scales its logical canvas to the window aspect ratio; layout and HUD
  scaling adapt to portrait and landscape windows.

## Troubleshooting

| Symptom | Resolution |
|---|---|
| `Unable to access jarfile target/landroid.jar` | Build first with `mvn clean package`, or use `run.bat` / `run.sh`, which build automatically. |
| `UnsupportedClassVersionError` | Use Java 8 or newer. The jar targets Java 8 bytecode. |
| `java.lang.HeadlessException` or a headless-environment message | Run the application in a graphical desktop session with Swing support. |
| `javac` or `mvn` not found | Install a JDK 8+ and Maven 3.6+; set `JAVA_HOME` if necessary. |
| `JAVA_HOME does not contain javac` | Point `JAVA_HOME` at a JDK, not a JRE. |

## References and attribution

Landroid Java is an independent Java/Swing implementation. It is not a fork of AOSP or of any
browser-based port. The original game design, behavior, strings, and visual assets belong to
their respective authors.

- **Android Open Source Project — `frameworks/base/packages/EasterEgg`**
  <https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/packages/EasterEgg>
  Reference for the game logic, physics constants, naming data, HUD strings, SVG ship shape,
  and `DroidSansMono.ttf`. Apache License 2.0.
- **lll69/landroid-web** — <https://github.com/lll69/landroid-web>
  Browser implementation of the Android 14/15/16/17 Easter eggs. Used as a cross-reference
  for Android 17 naming tables and rendering behavior. Apache License 2.0. No TypeScript
  source is vendored in this repository.
- **ariefenv-hash/android17-easter-egg-web** —
  <https://github.com/ariefenv-hash/android17-easter-egg-web>
  Additional Android 17 community reference consulted during implementation.
- **Kotlin standard library** — <https://github.com/JetBrains/kotlin>
  Reference for the `XorWowRandom` generator and shuffle semantics reimplemented in Java.
  Apache License 2.0.

## License

Copyright 2026 Landroid Java contributors.

Licensed under the Apache License, Version 2.0. See [LICENSE](LICENSE) for the full license
text and [NOTICE](NOTICE) for attribution details.

Android, Google, and the Android robot are trademarks of Google LLC.
