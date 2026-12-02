# Parity-completion batches: rules for every batch

Each batch owns only its own files, so batches merge without conflicts:

- Hooks: `mods/<batch>/` (entry point `<Batch>Hooks.install`, called from `mods/BatchHooks`).
- In-app menu screen: `mods/<batch>/<Batch>Menu.open` (row already in the Eclipse main menu).
- Catalog entries: `utils/feature/<Batch>Entries.java` (wrap account-risky entries in `risky(...)`).
- Strings: `res/values/strings_<batch>.xml` (English only; keys prefixed `<batch>_` or `cat_`).
- Parity rows: `tools/parity/overrides/<batch>.py`.
- Changelog, README and device-test lines: `docs/agent/batches/<batch>.md` (the manager folds them in).
- Tests: `app/src/test/java/.../mods/<batch>/`.

Do not edit shared files (DialogUtils, FeaturesFragment, Module, CatalogEntries, mapping.py, CHANGELOG,
README, strings_catalog.xml). If a shared change is unavoidable, keep it to a few lines and say so in the
batch notes. Never copy MyInsta code or assets.
