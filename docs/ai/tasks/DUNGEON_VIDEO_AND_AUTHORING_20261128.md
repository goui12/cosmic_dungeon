# Dungeon authoring, combat and CosmicVideos

**Completed.** [PR 287](https://github.com/goui12/cosmic_dungeon/pull/287) integrated the eight November 28 scopes from `6aafa3d4237c7dfa6c3dfc24865977b08fbdd2cc`. [PR 325](https://github.com/goui12/cosmic_dungeon/pull/325) later shipped the smaller 720p distribution. The packaging notes below describe the original version. See the [current installation guide](../../releases/1.9.4-beta.1.md) and [open playtests](../D1_REMAINING.md).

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
| 8.5 | Packaged the supplied 4K export and verified the embedded MP4, decoder isolation and final JAR size. The later 720p release cleared CurseForge review. In-game checks remain open. |

The actual export, licensed in-game checks and publication receipts are independent evidence. Only claim a platform or scenario was played when that run has been observed.

## Packaging for Batch 8.5

The production build used the supplied MP4 outside Git history. It contains H.264 video at 3840 × 2160 and 30 fps, plus stereo AAC audio at 48 kHz. Its duration is 363.666667 seconds.

| Verified artifact | Bytes | SHA-256 |
| --- | ---: | --- |
| Source MP4 and the identical MP4 stored inside the add-on | 1,133,141,530 | `02e9bdbed4373ca700f17e107a70cae637f4dc3842a6bd571f98724c94af4a2a` |
| `cosmicvideos/build/libs/CosmicVideos-1.8.17-beta.1.jar` | 1,263,019,794 | `4be2f7d96e8af348b84d624988214a8a2da0c4fdce8ccddce81cfe47c827abb1` |

The add-on is below the 2,000,000,000-byte CurseForge limit used by the packager. Archive inspection found the MP4 and decoder only in CosmicVideos. The gameplay and loading-screen JARs both passed that isolation check. An automated native decoder check read three RGBA video frames and 8,064 stereo audio sample frames from the packaged export using a simulated audio output.

To reproduce the production package on a build host with the original export, use `bash gradlew :cosmicvideos:releaseJar -PcosmicVideo=/absolute/path/to/CosmicIntro.mp4`. The [CosmicVideos workflow](../../../.github/workflows/cosmicvideos.yml) can also build from a numeric release asset ID for the source MP4 in this repository. That workflow produces the **CosmicVideos** artifact containing the JAR and its media receipt.

The small `CosmicVideos-fixture.jar` contains generated footage for automated tests. Licensed in-game checks remain in TESTING. Check first acceptance with and without the add-on, failure and Continue, a server confirmation arriving after the dialog closes, duplicate confirmations, two independent viewers, audible playback, Skip, Esc and natural completion. Verify the picture in a window and fullscreen and the return to the post-acceptance flow. CurseForge approved the [1.9.4-beta.1 video file](https://www.curseforge.com/minecraft/mc-mods/cosmicvideos/files/10515920).
