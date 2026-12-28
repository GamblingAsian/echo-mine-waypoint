# Echo Mine Waypoint (Minecraft 26.4.1, Fabric)

Points to the active island of the **Echo Mine** on Minebounds. The waypoint shows how far away the island
is, disappears when you get there, and comes back when the echo moves to another island. A small HUD timer
counts down to the next move.

## Get the jar

Download it from the [latest release](../../releases/latest) and put it in your `mods` folder with
Fabric Loader 0.20.1+ and Fabric API for 26.4.1. Minecraft 26.4.1 needs Java 25.

## Use

| Action | How |
| --- | --- |
| Turn the waypoint on or off | `V` |
| Settings and drag the timer to move it | `Z` |
| Check for and download a new version | `/updateechowaypoint` |

Both keys can be changed under **Options > Controls**. The color is `color` in `config/echowaypoint.json`.

The waypoint only shows while you are down in the Echo Mine's cave. It also comes back if you fall or walk more than 16 blocks away from the active island.

## Timer

The timer shows the longest the echo can still stay: it moves after 4 minutes, or sooner once 60% of the
island is mined. It starts at the server's chat message, so after you enter the mine it waits for the next
shift. It only shows in the Echo Mine.

## How it finds the island

- The active island is the only one made of Echo Sculk, the bright blue block. The mod looks for that block
  in the part of the cave your game has loaded. MineBounds sends it as an unpowered note block with note 8
  (read from the server's resource pack on 2026-12-28). If that changes, update `IslandScanner.java`.
- The chat message "Echo 9 is now active." gives the island its number. The mod remembers where each
  numbered island is, so it can point to one that is too far away to see. An island that is far away and
  has not been seen before gets a line of text until you are close enough.

It sends nothing to the Minecraft server.

## Is it allowed?

The [MineBounds rules](https://minebounds.com/rules) (read 2026-12-28) don't mention waypoint mods. They ask
players to open a ticket when they aren't sure.

## Auto update

Every green build on the main branch publishes a release named after `version` in `gradle.properties`. The
mod checks it at launch, downloads a newer jar and swaps it in when the game closes. The repository must be
public.

To send a change to players, raise `version`. To build on your own computer: `./gradlew build` with JDK 25.
