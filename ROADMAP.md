# Roadmap

## Done: Make the First Event Easy

- [x] **A small starter collection** — ready-to-use examples such as random rewards, server announcements, and temporary weather events. Shipped in `data/events.yml` and `data/lines.yml`.
- [x] **A short first-event guide** — walk from creating an event to triggering it, with useful command/placeholder examples in [docs/MAKING_FIRST_EVENT.md](docs/MAKING_FIRST_EVENT.md).

## Next, in priority order

1. **Clearer execution feedback** — say which condition failed, or that nothing in the pool was eligible, and keep the last outcome per line so `/mre lines info` can explain it; today only a console summary exists.
2. **Contain failures inside an event** — an action with an unknown type currently aborts the rest of the event and leaves the line mid-event; report it per action and keep going. Loading a broken event or line should also report what is wrong instead of aborting the data load.
3. **Survive a restart during a timed event** — persist the active event and its end time so end actions still run after a restart, instead of a world staying stormy forever.
4. **Tuning tools for lines** — a minimum gap between events, quiet hours, and a preview of how often each event in a pool would be picked, so weights stop being guesswork.
5. **Copy an event or event line** — make a variation without configuring everything again.
6. **A few more expressive actions** — particles, potion effects, fireworks; titles and action bars already shipped.
7. **A full action and condition reference** — a docs page built from the registered definitions (name, description, parameters), so the README tables are no longer the only source.

## Community-Led Next Steps
First priority in supported plugins:
1. SuperMines
2. 

More plugin integrations and reusable community event setups are natural next steps. Share the plugin you use and the event you want to create; a concrete use case helps us choose a useful next addition.