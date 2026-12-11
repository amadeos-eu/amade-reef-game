# amade-reef-game

**amade-reef-game** is an underwater arcade shooting game of the [amadeOS](https://github.com/amadeos-eu/amadeos) desktop. A sea serpent of segments winds down through a reef of corals towards your diving sub on the sea floor; every segment you hit becomes a coral and splits the serpent in two. Built on [amade-game-engine](https://github.com/amadeos-eu/amade-game-engine); runs on other operating systems as well.

![License](https://img.shields.io/badge/license-EUPL--1.2-blue)
![Java](https://img.shields.io/badge/Java-25-orange)

![Reef](docs/screenshots/amade-reef-game.png)

## Playing

- The **sub** moves on the sea floor, the lowest six rows: arrow keys or WASD, a gamepad's stick or d-pad, or the mouse (the sub swims towards the pointer). It cannot pass through corals.
- **Space**, the left mouse button or a gamepad's A fires. One shot is in the water at a time, so the closer the target, the faster you shoot.
- The **sea serpent** swims along its row until a coral or the edge is in its way, then moves one row down and turns. On the sea floor it winds up and down, and new single heads swim in from the sides.
- Every **segment** you hit becomes a **coral**, and what is behind it swims on as a serpent with a head of its own. A segment is worth 20 points, a head 150.
- **Corals** take four hits (2 points). After a lost sub, damaged corals grow back, 5 points each.
- The **crab** zigzags over the sea floor and eats corals (250, 500 or 750 points, more the closer it is). The **jellyfish** sinks when the sea floor is bare and leaves new corals; it takes two hits (300). The **ray** glides across and turns corals into **stinging anemones**: a serpent that touches one dives straight down (800).
- Shoot the **pearl clam** on the sea floor for ten seconds of double shot (two shots at a time).
- A wave is over when no segment is left; the next serpent is faster and brings more single heads. An extra sub every 15,000 points.
- **Difficulty** (Game menu): Easy, Normal, Hard, each with its own best scores.
- P or Esc pauses, F11 switches to full screen, F12 shows the frame times.

The look follows the desktop theme: a sunlit shallow reef in a light theme, the reef at night with glowing creatures in a dark one. Everything is drawn in code.

Texts in English, Deutsch, Français, Español and Italiano.

## Files

| What | Where |
|---|---|
| Settings (graphics, sound, difficulty, keys) | `~/.config/amadeos/reef/reef.properties` |
| Name for high scores | `~/.config/amadeos/reef/player.properties` |
| Best scores | `~/.local/share/amadeos/games/reef/<difficulty>.scores` |

Keys can be changed in the settings file, written as Java names them, several separated by spaces: `keys.fire=SPACE CONTROL`, and likewise `keys.left`, `keys.right`, `keys.up`, `keys.down`, `keys.pause`.

## Building

```bash
./gradlew test          # the window tests need a display (xvfb-run on servers)
./gradlew run
./gradlew deb           # build/distributions/amade-reef-game_<version>_all.deb
./gradlew installToAmadeOs   # copies the package to ../amadeos/config/packages.chroot/
./gradlew screenshots -Pshots=<folder>   # the handbook's pictures, drawn without a screen
```

With `../amade-game-engine` (and `../amade-commons`) checked out next to this repository, Gradle builds those checkouts instead of the JitPack versions.

## Structure

- `domain`: the rules without user interface, in cells and seconds. `Game` (one step at a time, events for what happened), `Serpent` (a `tile.Chain` of the engine and the way it winds), `Reef` (the corals), `Sub`, `Shot`, `Creature` (crab, jellyfish, ray), `Clam`, `Pilot` (the computer player of the title screen), `Field` (sizes, speeds, points), `Difficulty`.
- `repository`: `ReefSettings`.
- `ui.game`: `ReefGame` (loop, controls, scenes), `ReefPainter` and `Figures` (everything drawn in code, cached as sprites), `Effects` (bubbles, point labels, sounds, the serpent's pulse), `Hud`, `SoundBank`, `Music`.
- `ui.main`: Model-View-Presenter around the field: `ReefPresenter` (menu commands, settings, best scores per difficulty), `ReefView`, `ReefWindow`.

Comments of the form `// --8<-- [start:name]` mark the excerpts the [Game Developer's Handbook](https://docs.amadeos.eu/amade-game-engine/) quotes; chapter 80 is about this game.
