# Dungeon authoring, combat and CosmicVideos

The November 28 set starts at `6aafa3d4237c7dfa6c3dfc24865977b08fbdd2cc`. The eight scopes share one integration branch. Game builds and CI use GitHub source. Only the gameplay runtime belongs on the official server.

| Batch | Acceptance |
| --- | --- |
| 1 | Check tutorial icons, captions, readable locked objectives and the Watson outcome fork at two GUI scales. Old players retain the rest of their progress. Try both teleport aliases, a mixed-case destination and an ambiguous legacy pair. |
| 2 | Try plain and named rockets in both hands, with Elytra, a bow and a crossbow. Test a charged crossbow handed to another class. Confirm ordinary arrows and the hire’s generated crossbow shot. |
| 3 | Kill two zombies from different spawners. An empty table drops nothing. A 100% row for two diamond swords gives two. Copy named enchanted armor with Add drop, change count and chance, save, reload and retest. Check loaded and previously unloaded authored spawners, saved presets and a naturally spawned mob. |
| 4 | Open and close a wall with a Wither spawner in range of two players. One clear line suffices. Place, remove and replace Watson in a template. Inspect all six preview flags and start an instance with empty flag sites. |
| 5 | Use a Developer and a Dungeoneer on separate clients. Inspect rooms above, below and beside a wall. Validate radius changes, motion, exposed surfaces, rank loss, disconnect and disabling the effect. Collision and other clients’ views stay authoritative. |
| 6 | Accept with two players independently. Check the map, duplicate notification, replay, missing add-on, failure, Skip, Esc and natural completion. Restore the live selector after a resize. |
| 7 | Play with sound in a window and fullscreen. Verify aspect ratio, control responsiveness, cleanup and supported platform natives. A small synthetic clip exercises the decoder independently of the original export. |
| 8 | Complete coding and verify the integrated game and optional player with generated 4K footage. Check artifact isolation, change-of-window geometry, cancellation, codec and desktop compatibility, and dedicated-server startup without the add-on. |
| 8.5 (deferred) | Cameron will provide a link to Dad’s finished 4K export. Only then can this batch be considered. Inspect the actual export, build the production add-on, compare source and embedded SHA-256, confirm the final JAR fits CurseForge, and report filename, bytes and location. Beta publication and the official server update belong to this batch. |

The actual export, licensed in-game checks and publication receipts are independent evidence. Only claim a platform or scenario was played when that run has been observed.

## Packaging for Batch 8.5

The [CosmicVideos workflow](../../../.github/workflows/cosmicvideos.yml) accepts the numeric ID of a release asset in this repository. The MP4 stays outside Git history. A build host with an existing copy can use `bash gradlew :cosmicvideos:releaseJar -PcosmicVideo=/absolute/path/to/CosmicIntro.mp4`. The verified player and movie are written to `cosmicvideos/build/libs/CosmicVideos-<version>.jar`. On GitHub, download the **CosmicVideos** workflow artifact for the JAR and its media receipt.

The small `CosmicVideos-fixture.jar` built for native verification contains generated footage and belongs only to testing. Licensed checks during Batch 8.5 include first acceptance with and without the add-on, a server confirmation arriving after the dialog closes, two independent viewers, audible playback, both skip controls and natural completion.
