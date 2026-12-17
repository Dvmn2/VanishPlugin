# VanishPlugin

Paper plugin that lets administrators disappear completely for visible players. Vanished players see
everybody; visible players see only visible ones.

## Features

- Hidden from the world, the player list, the server list and the online count.
- No join, quit, death or advancement messages.
- Mobs, pressure plates and sculk sensors ignore vanished players.
- Item, arrow and experience pickup toggle, remembered for each mode.
- The mode survives reconnects and restarts.

## Requirements

- Paper 1.21.11, Java 21

## Installation

1. Put `VanishPlugin-<version>.jar` into the `plugins` folder.
2. Start the server; `plugins/VanishPlugin/config.yml` is created.

## Commands

| Command | Permission | Description |
|---|---|---|
| `/vanish` | `vanish.use` | Toggle your mode |
| `/vanish on\|off [players]` | `vanish.use`, for others `vanish.others` | Set the mode |
| `/vanish pickup` | `vanish.pickup` | Toggle your pickup in the current mode |
| `/vanish pickup on\|off [players]` | `vanish.pickup`, for others `vanish.others` | Set pickup |
| `/vanish list` | `vanish.use` | List vanished players, also while you are visible |
| `/vanish reload` | `vanish.reload` | Reload `config.yml` |

## Permissions

| Permission | Default | Description |
|---|---|---|
| `vanish.use` | op | Own mode and the list |
| `vanish.others` | op | Change other players |
| `vanish.pickup` | op | Own pickup toggle |
| `vanish.reload` | op | Reload the config |
| `vanish.admin` | op | All of the above |

## Configuration

File: `plugins/VanishPlugin/config.yml`

| Key | Type | Default | Range | Description |
|---|---|---|---|---|
| `settings.language` | string | `auto` | `ru`, `en`, `auto` | Message language |
| `settings.fake-messages-enabled` | boolean | `true` | `true`, `false` | Fake leave/join message on mode change |
| `settings.indicator-enabled` | boolean | `true` | `true`, `false` | Reminder above the hotbar |
| `settings.mute-command-feedback` | boolean | `true` | `true`, `false` | No command broadcasts to visible players |
| `settings.vanished-chat-commands-enabled` | boolean | `false` | `true`, `false` | Let vanished players use `/me`, `/say`, `/teammsg`, `/msg` towards visible players |
| `settings.guarded-commands` | list | see file | command names | Commands that cannot find vanished players |

## Data

`plugins/VanishPlugin/data.yml`. Copy it to back up; delete it with the server stopped to reset.

## Companion mod

None.

## Troubleshooting

- Visible players notice opened chests or broken blocks: world changes are not hidden.
- "Sleeping" counter includes vanished players: this is a server limitation; the night skip works.
- A vanished player cannot use `/me`, `/say` or message a visible player: these would reveal them. Allow it with
  `settings.vanished-chat-commands-enabled`.

## License

All rights reserved.
