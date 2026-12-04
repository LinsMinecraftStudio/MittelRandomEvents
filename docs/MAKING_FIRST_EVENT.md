# Your First Event in Five Minutes

This guide walks you from a fresh install to a running event line, then shows how to change it.
It uses the starter content that ships with the plugin, so you can see a working pipeline before
writing any YAML.

## Before you start

- A Paper server that matches the plugin's `api-version`.
- [MittelLib](https://github.com/LinsMinecraftStudio/MittelLib) installed, because the plugin depends on it.
- An operator account (or these permissions: `mittelrandomevents.gui`, `mittelrandomevents.create_events`,
  `mittelrandomevents.create_lines`, `mittelrandomevents.reload`).

## What ships with the plugin

On first start, MittelRandomEvents writes three example events to `plugins/MittelRandomEvents/data/events.yml`
and one event line to `plugins/MittelRandomEvents/data/lines.yml`:

| Definition | What it does |
|---|---|
| `lucky_blessing` | Picks 3 online players, plays a level-up sound, sends them a message and runs `give %player% minecraft:diamond 3` for each of them |
| `server_announcement` | Shows a title and subtitle to everyone, plays a bell and broadcasts a message |
| `storm_front` | Picks one world, makes it storm for 10 minutes, then restores the weather in its end actions |
| `starter_demo` (line) | Picks one of the three events, or a quiet empty slot. It ships without a Cron expression, so it does not run on its own |

The events are enabled, but the starter line is not scheduled: run it once to see the pipeline,
then schedule it if you want it to repeat (both are shown below). If you already had data files
before updating, nothing is overwritten — use the GUI or copy the examples from this guide instead.

## See it run right now

```
/mre lines run starter_demo
```

`run` executes the line once and reports the execution summary to you, which is the fastest way to
check actions, conditions and permissions. To try a single event, add it to your own line or run the
line several times until it is picked.

## Schedule starter_demo

Setting a Cron expression schedules the line right away — no restart needed:

```
/mre lines set starter_demo cron 0 20 * * *
```

`starter_demo` now runs every day at 20:00 server time and picks one event, or the empty slot.
Check both the expression and the task state with:

```
/mre lines info starter_demo
```

It reports `cron=0 20 * * *` and `running=true`; the line list in the GUI shows the same state. Pause
and resume the schedule without losing the expression:

```
/mre lines stop starter_demo
/mre lines start starter_demo
```

The line's **Cron Schedule** item in the GUI does the same; leave it blank to disable automatic
execution.

## Build one with the GUI

1. `/mre gui` opens the main menu. Open **Events**.
2. Click the emerald **Create** item and enter an id such as `welcome_party`. Ids use lowercase
   letters, numbers, `_` and `-`.
3. Open the new event and use its **Actions** menu:
   - **Create** → `broadcast` → set `message` to `<gold>Welcome to the server!</gold>`.
   - Add `send_title` and fill in `title` and `subtitle`.
   - Add `play_sound` and set `sound` to `minecraft:entity.player.levelup`.
4. Every action runs in the order shown. Use right-click in the action list to delete an action.
5. Go back to the main menu, open **Lines**, and create a line (for example `welcome_line`) with a
   cron expression.
6. Open the line, add `welcome_party` to its event pool, and set a weight (1.0 is a good start).
7. Press **Start** (or run `/mre lines start welcome_line`) and the line is scheduled.

Everything you click is saved immediately to `data/events.yml` and `data/lines.yml`.

## Build one with commands

Commands manage definitions; actions and conditions are edited in the GUI.

```
/mre events create welcome_party <gold>Welcome Party
/mre lines create welcome_line 0 20 * * *
/mre lines add-event welcome_line welcome_party 1.0
/mre lines start welcome_line
/mre lines run welcome_line
```

`create` stores the line but does not schedule it: `start` (or `/mre reload`) starts every line that
has a Cron expression, and `run` executes the line once immediately.

Cron uses the five-field Unix form: `minute hour day-of-month month day-of-week`. A few examples:

| Expression | Meaning |
|---|---|
| `0 20 * * *` | Every day at 20:00 |
| `*/30 * * * *` | Every 30 minutes |
| `0 9 * * 1` | Every Monday at 09:00 |
| `0 0 1 * *` | The first day of every month at midnight |

## Build one in YAML

The same pipeline as text. Add the event to `data/events.yml`:

```yaml
welcome_party:
  enabled: true
  duration-seconds: 0
  display-name: "<gold><bold>Welcome Party"
  icon: CAKE
  conditions:
    - type: players
      parameters:
        min: 1
  start-actions:
    - type: broadcast
      parameters:
        message: "<gold>Welcome to the server, everyone!</gold>"
    - type: select_players
      parameters:
        amount: 3
    - type: send_title
      parameters:
        title: "<gold>Welcome!"
        subtitle: "<gray>Enjoy your stay."
  end-actions: []
```

Conditions are checked before any action runs, so `players` and `worlds` see the initial selection:
every online player and every loaded world. `select_players` and `select_worlds` narrow that
selection for the actions that follow.

Then attach it in `data/lines.yml`:

```yaml
welcome_line:
  cron: "0 20 * * *"
  icon: CLOCK
  events:
    welcome_party:
      kind: reference
      weight: 1.0
```

Every line owns at most one `empty` slot, and it only competes inside that line. Add an `empty`
section to put it into the line's event pool:

```yaml
welcome_line:
  empty:
    enabled: true
    weight: 1.0
    display-name: "<gray>Nothing happens tonight"
  events:
    welcome_party:
      kind: reference
      weight: 1.0
```

With these weights the line does nothing half of the time. Leave the section out (or set
`weight: 0`) to always run one of the events. Older files that still list an entry with
`kind: empty` are converted to this line-level slot when they are loaded.

`enabled` and `display-name` are optional: `enabled: false` keeps the slot out of the pool without
losing its weight, and a blank `display-name` makes the empty show the localized
`mre.line.empty` text ("Nothing happens") wherever it is named. On the line screen the
**Empty Event** item toggles the slot with a left-click, sets its weight with a right-click and
its display name with a shift-click. `/mre lines info <line>` reports `empty=` and `empty_weight=`,
and `%mittelrandomevents_current_event_display_name_<line>%` returns the empty display name, or the
no-event text while it is blank.

A line with a Cron expression is scheduled the next time the plugin starts or reloads; leave `cron`
out of the file to keep a line manual and use `/mre lines run` for single executions.

Finally reload:

```
/mre reload
```

`reload` re-reads both files, restarts every cron task and sends a confirmation message.

## Useful placeholders

- Message, title, action bar and command text accepts MiniMessage: `<gold>`, `<bold>`, `<gradient:...>`.
- `execute_console_command` with `runForEachPlayer: true` expands `%player%`, `%playerUuid%`,
  `%playerWorld%`, `%playerX%`, `%playerY%`, `%playerZ%` for each selected player.
- Any action parameter can be inserted into a console command with `%parameterName%`, for example
  `command: "give %player% minecraft:diamond %rewardAmount%"`.
- When PlaceholderAPI is installed, `%placeholder%` values are resolved for player-targeted text.
- Event and line info is exposed as `%mittelrandomevents_event_count%`,
  `%mittelrandomevents_line_running_LINE_ID%` and others; see the README placeholder tables.

## Troubleshooting

| Symptom | Check |
|---|---|
| `/mre lines run starter_demo` prints "no eligible event" | The event is disabled, or its conditions fail. Start with `players`, `server_online_players` and `world_time`. |
| Nothing happens at 20:00 | `starter_demo` has no Cron expression until you set one, and a stopped line stays idle: `/mre lines info starter_demo` shows both. |
| The same event keeps winning | Weights decide the role. Lower the event's weight or raise the others, including the empty slot. |
| A broadcast is empty or shows `%placeholder%` | The placeholder needs PlaceholderAPI (or MiniPlaceholders) and a player context. |
| An action reports a missing parameter | Open the event in the GUI; the action's parameter list shows what still needs a value. |

## Where to go next

- Action and condition reference: see the tables in the [README](../README.md).
- Custom actions, events and lines from your own plugin: the "For Developers" section of the README and
  `MittelRandomEventsAPI`.
- Ready-made ideas: the [roadmap](../ROADMAP.md) lists what is coming next.
