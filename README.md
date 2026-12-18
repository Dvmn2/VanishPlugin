# VanishPlugin

Paper plugin that lets administrators disappear completely for visible players.

## Requirements

- Minecraft 1.21.11, Paper, Java 21

## Build and run

```bash
./gradlew build      # build/libs/VanishPlugin-<version>.jar
./gradlew runServer  # Paper 1.21.11 test server
```

## Architecture

| Class | Responsibility |
|---|---|
| `VanishPlugin` | composition root: wiring, enable/disable order |
| `VanishManager` | vanish state, visibility, player traits, permission guards, tab list mark |
| `VanishSettings` | config snapshot |
| `Lang`, `Permissions` | messages and permission names |
| `command.VanishCommand` | `/vanish` tree |
| `listener.ConnectionListener` | join/quit messages, server list |
| `listener.TraceListener` | death and advancement messages, mob targeting, plates, vibrations |
| `listener.PickupListener` | pickup toggle |
| `listener.CommandGuardListener` | vanilla commands that would reveal vanished players |
| `storage.PlayerState`, `storage.PlayerStateStore` | saved choices and `data.yml` |

Threading: everything runs on the main thread. Enable order: settings, manager, listeners, command.
On disable the state is saved; players are revealed only if the server is not stopping.

## Public API

None. Other plugins can use `Player#canSee`, which reflects the vanish state.

## Protocol

None.

## Data and files

`data.yml`, format `version: 1`: per player UUID `vanished`, `pickup-visible`, `pickup-vanished`.

## Conventions and constraints

- Visibility uses only `Player#hidePlayer`, so Plasmo Voice and ChatFixPlugin follow it without a dependency.
- Visibility is applied at `LOWEST` priority of `PlayerJoinEvent`, before the server announces the player.
- Not covered with the Paper API: block changes and some block sounds and animations (chest lids), the
  "players sleeping" counter (vanished players are counted as sleeping), selectors such as `@a` typed by
  visible operators, scoreboard teams, the query protocol.

## License

All rights reserved.
