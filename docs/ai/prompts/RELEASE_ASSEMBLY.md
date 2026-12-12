# Release Assembly Prompt

- **Target version:** `<version>`; **fragment selection:** `<range>`; **constraints:** `<constraints>`.

Read `AGENTS.md`, `docs/ai/ARCHITECTURE_INDEX.md`, current release notes, and the changes in `docs/releases/fragments/`. Use `docs/releases/<version>.md` for the target release. Earlier versions live under `docs/releases/old-update-notes/`. Combine selected fragments into correct sections; preserve technical facts, compatibility/migration instructions, manual-QA limits, and player/developer boundaries. Remove duplicates, retain useful organization/cross-links, and add headings only when needed. Never overstate testing or migration evidence.

Modify no runtime code, resources, Gradle, workflows, or generated files. Archive successfully incorporated fragments under `docs/releases/old-update-notes/fragments/` and update the indexes. Retain unrelated and future fragments, then verify no information was lost. Check links, archived files, the diff and any affected JSON. Apply the validation rules in `AGENTS.md`. Commit, push, create/update one PR, and never merge.
