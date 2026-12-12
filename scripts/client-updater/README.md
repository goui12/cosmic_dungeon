# Legacy Windows TEST client updater

This utility reads a historical test feed and replaces only the core JAR. For current installations, follow the [release instructions](../../README.md#install) and install matching core and minimap files. A normal build or official server installation no longer publishes this test feed.

## Using an existing TEST profile

Copy Update-CosmicDungeon.ps1 and Update-CosmicDungeon.bat with the matching CurseForge profile's mods folder. Make a shortcut to the BAT in its new location. No Cameron-specific path, administrator rights, Git installation, token, SFTP credentials or Windows startup task is needed.

Close Minecraft, double-click the BAT, then open the copied profile in CurseForge and press Play when the updater reports success. The BAT keeps its window visible. It does not authenticate or auto-launch a game, and it does not run a background watcher. The updater identifies the selected artifact by SHA-256.

The public test-builds branch has two slots:

- `latest-built` holds the latest explicitly published legacy build.
- `current-test` identifies the verified legacy TEST deployment downloaded by this utility.

The updater pins the manifest and JAR to one artifact-branch commit. This prevents a concurrent publish from mixing revisions. The manifest sourceCommit identifies the source checkpoint; sourceFingerprint identifies the build inputs when available. Pre-commit candidate builds may include uncommitted source edits and are not advertised to testers. Ordinary git source branches do not acquire these binaries.

Only the main cosmicdungeon-x.y.z.jar is managed. The loading-screen module, other mods, saves and settings are preserved. If the baseline Minecraft/NeoForge versions or other dependencies change, distribute an updated profile separately. The copied profile must initially use Minecraft 1.21.10 and NeoForge 21.10.64.

Downloads have size, SHA-256 and mod-metadata checks. Old main-mod JARs are moved to a timestamped backup under the instance's CosmicDungeonUpdater/backups directory. Partial swaps roll back; an interrupted process leaves a pending.json journal and refuses another update until recovery. Never restore backups while Minecraft is running. Unknown Java processes conservatively block a replacement; no process is killed.

## Developer publishing

The old feed is opt-in. See [local workflow](../../docs/LOCAL_AI_WORKFLOW.md) for the dedicated legacy option. Keep TEST receipts and the artifact branch separate from [official delivery](../../docs/CURSEFORGE_RELEASES.md). A normal release does not advance either slot.

Validation command: powershell.exe -NoProfile -File scripts/test-client-updater.ps1. All fixtures use temporary directories and mocked downloads. For a live read-only check from a copied mods folder: powershell.exe -NoProfile -File Update-CosmicDungeon.ps1 -CheckOnly. Exit 0 means current; exit 10 means an update is available; exit 1 means an error.
