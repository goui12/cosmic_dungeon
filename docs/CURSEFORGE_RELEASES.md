# CurseForge release workflow

Main project: https://www.curseforge.com/minecraft/mc-mods/cosmic-dungeon (1326805).
Manage projects: https://authors.curseforge.com/.

[Current update notes](releases/1.9.0.md) · [Old Update Notes](releases/old-update-notes/README.md) · [Installation](../README.md#install) · [Upgrade checklist](README.md#before-opening-an-older-world)

The publisher reads `docs/releases/<version>.md` at the tagged commit. Keep the current notes at that path. When archiving completed work, move earlier notes and their fragments together, update the indexes and check relative links. A documentation correction on `main` leaves the release tag, binaries and CurseForge submissions intact. The GitHub release description is a separate copy.

## Versions and release triggers

`gradle.properties` is authoritative. Use `major.minor.patch-alpha.N`,
`major.minor.patch-beta.N`, or `major.minor.patch`. Every new distributed test update
increments the patch number; a rebuild of unchanged inputs does not consume a version.
Use `python scripts/curseforge_release.py bump --channel alpha` for the next test,
`--channel beta` for a completed set, and `--channel release` only after its beta has
passed the user's gameplay acceptance. The stable promotion removes the beta suffix.
Create `docs/releases/<version>.md` for every distributed version.

Push an annotated `v<mod_version>` tag to publish automatically. The CurseForge Release
workflow checks the tag, version inside the main JAR, loading-helper metadata, JSON,
publishing regression tests, native Java tests, and GameTests before uploading.
Beta/stable tags must point to source already merged into main. Alpha tags may point
to a task branch. The workflow also creates a GitHub release containing the gameplay,
loading-screen and minimap JARs
and an upload receipt. Never overwrite/reuse a tag for changed inputs.

Completed source batch sets must be merged into main through a reviewed, validated PR;
this is standing authorization from Cameron on 2026-10-04. Never merge test-builds
into main. Stable promotion still waits for full beta testing.

## Credentials

GitHub repository secret: `CURSEFORGE_API_TOKEN`. The workflow injects it only into
the publishing step after validation; no secrets are used in pull-request builds.
Locally, `scripts/publish-curseforge.ps1` validates by default and uploads only with
`-Upload`. It accepts the process environment variable or imports the existing
current-user DPAPI credential at `%LOCALAPPDATA%/CosmicDungeon/secrets/curseforge.credential.xml`.
It restores the prior process environment afterward. Never log token values, pass them
on command lines, commit them to Gradle properties, or send them in chat.

Normal uploads use GitHub Actions as the single publisher. A manual fallback must first
download the tag's `curseforge-receipt.json` from its GitHub release into the local
receipt path (`../CosmicDungeon_AI/releases/<tag>/curseforge-receipt.json`). Do not run
the fallback concurrently with Actions. Local fallback checks the exact tag/HEAD.
After manual publication, save that receipt back onto the same GitHub release.

## Loading-screen distribution

NeoForge 10.0.32 discovers early services in top-level JARs before normal mod discovery.
The common gameplay JAR and client startup helper remain separate. With the companion
configured, each release uploads the helper there and the gameplay JAR to the main
project. Without a companion, or when resuming a legacy main file whose companion
relation was never uploaded, an additional-file archive preserves the helper; this is
**not** app-managed installation. A processing parent can reject an archive attachment;
reconcile the owner console and wait for parent approval before a controlled retry. Ordinary clients can play using NeoForge's default startup
screen without this optional cosmetic component.

The companion **Cosmic Dungeon Loading Screen** now exists under the same owner:
project ID `1727305`, slug `cosmic-dungeon-loading-screen`, with client-only file metadata.
GitHub Actions variables `CURSEFORGE_LOADING_PROJECT_ID` and
`CURSEFORGE_LOADING_PROJECT_SLUG` contain these values. Both projects receive
the exact matching version automatically. Set the repository variable
CURSEFORGE_LOADING_RELATION_APPROVED=true only after the companion project is approved.
The CLI equivalent is --link-loading (or the same process environment variable).
Until then, new uploads omit that optional dependency and record pending_relation.
Both exact JARs remain on their respective CurseForge projects and the GitHub prerelease;
no redundant archive is attached to a processing parent for these explicitly deferred pairs.
The companion may remain unavailable publicly until moderation completes; use the GitHub
helper download or transitional updater meanwhile. This does not claim app migration is complete.
Approved future releases can declare the optional visual dependency so dedicated servers
do not require the helper. Changing the flag never rewrites an already accepted file.
Older unlinked receipts without this explicit deferred-pair evidence retain archive recovery.
Install both projects once in the client profile, and enable Beta (Alpha for testers).
App recognition and both updates remain licensed manual QA, not a local-install or legacy-feed gate for a batch.

Clients update through CurseForge. Do not copy runtime/helper JARs into Cameron's local test profile during a batch.
The helper bundles the theme JSON and four authored PNGs. Before NeoForge loads the theme,
the selected Cosmic provider installs/refreshes only its own assets under config/fml,
preserving unrelated files and settings. Unchanged files are not rewritten. Asset preparation
failure is logged, and NeoForge's existing theme fallback remains available.

For a new profile, set `earlyLoadingScreenTheme = "cosmicdungeon"` and `earlyWindowProvider = "cosmicdungeon"`
in `config/fml.toml`, preserving unrelated settings. Never put the helper on the server.
This one-time profile setup can also be distributed as a CurseForge modpack after a
separate modpack project is created. The main mod upload does not distribute a world/map.

## Cosmic Dungeon Minimap distribution

The Cosmic Dungeon Minimap project ID is `1840513`. Starting with 1.8.19 Alpha 1,
the tag publisher submits the matching minimap there with the same release channel,
Client and Server labels, and a required dependency on Cosmic Dungeon. Install the
core and minimap on clients and dedicated servers. The GitHub release also carries
both files while CurseForge moderation is pending.

The tag workflow checks the minimap’s mod ID, embedded version, entry point and
required core dependency. Its build and publication jobs compare the companion’s
SHA-256 before upload. The GitHub release's `curseforge-receipt.json` records
the tagged commit, version, `sha256.minimap` and the project and file IDs in
`files.minimap`. Historical receipts without `minimap_project` retain their
original upload scope. The 1.8.18 Beta 1 minimap was submitted separately.

When the CurseForge modpack manifest is created, include the matching core and
minimap files in `files` with `required: true` for each. Use the minimap’s own
approved CurseForge project and file IDs. Include the same version in the server
pack. The current repository contains no pack manifest.

### Official server installation from a temporary folder

For a Beta or stable gameplay pair, use PowerShell under the Windows account that
owns the pinned official WinSCP site. An authenticated GitHub CLI, the confirmed
release tag and the reviewed deployment-script commit are required. Normally the
script commit is the release commit; use a reviewed later commit for a deployment
tooling fix. Run from any folder, outside existing checkouts. Replace the two
placeholders with the exact tag and 40-character commit.

```powershell
$tag = 'v<release-version>'
$scriptCommit = '<reviewed-deployment-script-commit>'
if ($scriptCommit -cnotmatch '^[0-9a-f]{40}$') { throw 'Expected a full deployment-script commit.' }
$cache = Join-Path $env:USERPROFILE 'Documents\mod_development\CosmicDungeon_AI'
$tmp = Join-Path $env:TEMP ('CosmicDeploy-' + [guid]::NewGuid().ToString('N'))
[void][IO.Directory]::CreateDirectory($tmp)
$names = 'cd-common.ps1','deploy-server-core.ps1','official-server-session.ps1','deploy-pair-core.ps1','deploy-official-pair.ps1','deploy-mod.ps1'
foreach ($name in $names) {
    $file = gh api --hostname github.com "repos/goui12/cosmic_dungeon/contents/scripts/${name}?ref=$scriptCommit" | ConvertFrom-Json
    if ($LASTEXITCODE -ne 0 -or $file.type -cne 'file' -or $file.encoding -cne 'base64') { throw "Cannot retrieve $name" }
    [IO.File]::WriteAllBytes((Join-Path $tmp $name),[Convert]::FromBase64String($file.content))
}
$entry = Join-Path $tmp 'deploy-mod.ps1'
& $entry -Tag $tag -CacheRoot $cache
& $entry -Tag $tag -CacheRoot $cache -Apply
```

The dry run inspects the release, receipt, old inventory and shutdown evidence.
Apply stages the exact two GitHub assets outside the mods directory, rechecks
shutdown, then backs up old files and moves both stages into place. Keep the
server stopped throughout. The receipt is
`CosmicDungeon_AI/releases/<tag>/official/server-installation.json`.
Use the established single-JAR command for historical core-only releases.

A pending transaction blocks fresh deployment. With the server still stopped,
pass `-Apply -Reconcile Finish` to resume a known pair or `-Apply -Reconcile Restore`
to restore the old set, including a first install that had no prior minimap. Both
commands use the journal and inspect recorded paths before any uncertain rename.
An unacknowledged upload can be retained outside the mods directory by restoring
and then starting a fresh transaction. If neither exact file arrangement matches,
preserve the pending journal, remote stages and backups for manual reconciliation.

## Cosmic Console distribution

Project `1893331` is the optional desktop client. The 1.9.4 Beta 1 release validates the shared JAR for launcher leakage and checks the standalone desktop classes. A separate job submits the client only after GitHub has published gameplay. Its receipt files are `cosmicconsole-attempt.json` and `cosmicconsole-accepted.json`. Reconcile a missing result in the author dashboard before any retry. Do not install the client on a dedicated server.

The console project pins its own version and requires a compatible core with the v1 client interface. A later core-only tag leaves existing console uploads alone. For a new companion release, update the pinned version and the release selection in the tag workflow together.

## CosmicVideos distribution

For `v1.9.4-beta.1` the separate video job retrieves the verified original from the 1.8.17 Beta 1 GitHub release. It encodes a 720p copy, checks the full decode, frame count, duration, aspect ratio and audio packets, then packages the client. Only a definite upload size refusal advances to 540p, 480p or 360p. Each attempt has its own record. Pending moderation, a timeout or an unclear response never triggers another submission. A manual video-only dispatch on this tag uses the same receipts. The archival packaging instructions below cover older releases.


Project `1838591` distributes the optional CosmicVideos client mod. Upload the verified
`CosmicVideos-<version>.jar` and `CosmicVideos-<version>-receipt.json` as release assets
on the matching published GitHub tag. For a packaging-workflow build, rename its
`media-receipt.json` to that release filename. The source movie stays outside Git.

Run **CurseForge Release** on `main` with the existing `tag` and `cosmicvideos_only`
selected. This submits the verified JAR to the CosmicVideos project with the Client,
NeoForge, Java 21 and Minecraft version labels, and requires Cosmic Dungeon.
The action checks the previous gameplay acceptance receipt and both the archive and
embedded movie hashes. Its upload streams from the runner’s disk.

The same GitHub release holds `cosmicvideos-curseforge-attempt.json` and, once accepted,
`cosmicvideos-curseforge-accepted.json` with the returned CurseForge file ID. On an
interrupted upload, inspect the author console and the workflow’s receipt artifact.
If CurseForge accepted it, record its confirmed ID with the same identity in the
accepted receipt. Clear an attempt for another submission only after confirming that
CurseForge did not receive that file. A repeated dispatch with a valid accepted receipt
reports the existing ID. App availability follows CurseForge moderation.

## Receipts, retries, and moderation

The publisher records the source commit, each artifact’s SHA-256, project IDs and returned file IDs.
Each upload is checkpointed before submission and immediately after CurseForge responds.
Successful roles are skipped on a retry. An unresolved `pending` entry blocks another
upload: inspect the author console and reconcile the file ID rather than blindly posting
again. GitHub retains this checkpoint in a draft release even if a job is interrupted.
Accepted upload is not proof of moderation approval or visibility in the app.

## Batch finish by channel (Cameron, 2026-11-21)

Alpha builds finish after successful runtime/companion publication. Retain the publication receipt and complete the batch: no sFTP, server-state checks, deployment runtime download or pending server-delivery gate. Record server delivery as not required, never deployed. No local-client installs or additional hash checks.

Beta and stable builds deploy to the stopped official server after publication.
For releases carrying the core and minimap, follow [the paired installation procedure](#official-server-installation-from-a-temporary-folder).
For older core-only releases, run `scripts/deploy-mod.ps1 -Jar <runtime> -ReleaseReceipt <receipt>` with the tagged assets.
Add `-Apply` after the dry run verifies shutdown.
CI retains full build/test/version/hash provenance. No extra post-publication artifact,
staging or installed/readback hashes. Deployment retains pinned SFTP, exact source/version/
receipt, byte counts, acknowledged transfer/renames and a transaction journal.
Preserve server.properties, unrelated mods and worlds. No restart or client launch.

Only the official server receives the published runtime directly. Goggins uses its saved WinSCP site `cosmicdungeon`, the pinned ed25519 host key and the official SFTP account ending in `.463499`. Official receipts identify the account and live under `releases/v<version>/official/` in the local AI cache. No local-client/helper installation, client-process
gate, hash parity or routine current-test feed remains. After acknowledged sFTP, save
one compact completion receipt and stop at the requested batch limit.
Unknown state or pending journal blocks replacement. Reconcile uncertain operations
using planned paths/receipts before retrying. Legacy updater is explicit opt-in.

## API version-name correction (2026-10-04)

Use the official upload API's gameVersionNames field. The game/versions endpoint has
multiple same-name Minecraft entries belonging to different dependencies. Type ID 1
is not a universal Minecraft mod version namespace; selecting it caused HTTP400/API1009
for 1.21.10 (ID13966). Project-scoped name resolution avoids that ambiguity.
The publisher validates requested names and keeps additional files version-free so
they inherit their parent. API failures report bounded, credential-redacted error
fields and still retain pending receipts until their outcome is reconciled.

Official contract: https://support.curseforge.com/support/solutions/articles/9000197321-curseforge-api

Dependency relation projectID values must be JSON integers: the live API rejects quoted
IDs with HTTP400/API1002 despite the documentation example.

The receipt records the companion ID/slug actually sent with a successful main upload.
A reused older main without that evidence retains its archive fallback even after a
companion is enabled; a retry never claims it added metadata to an already uploaded file.

## Earlier publisher records

The publisher supports both `major.minor.patch-beta` and numbered `-beta.N` versions. Use matching versions in the release notes, tag and JARs. See [previous upload and versioning decisions](releases/old-update-notes/guide-history.md#publisher-history) for the first upload recovery and older beta naming.
