# Menu branding and preview

## Install the optional loading screen

Put the matching `cosmicdungeon-1.9.0-loading-screen.jar` in the **client** profile’s `mods` folder alongside the core and minimap. The [release](https://github.com/goui12/cosmic_dungeon/releases/tag/v1.9.0) includes the helper separately. Leave it off dedicated servers.

Close the game and back up `config/fml.toml`. Set the existing `earlyLoadingScreenTheme` and `earlyWindowProvider` entries to `"cosmicdungeon"` in that profile. Preserve the rest of the file. The helper supplies the theme JSON and four startup PNGs. It updates only its own files when their contents change. To return to the original loading screen, restore both earlier settings before removing the helper.

The core mod supplies the menu panorama, title, splashes and music. See the [installation guide](../../README.md#install) for the complete set of files.

## Run the preview

From the repository root with Java 21, run `./gradlew.bat runClient`, or use the Gradle
runClient task in IntelliJ. Refresh the Gradle project first if using an existing generated
IDE Client configuration. The early-loading theme is already prepared for this checkout.

The `prepareCosmicLoadingTheme` task runs before the development client and on IDE sync.
It builds the separate loading-screen helper JAR for the client runtime, copies the theme
and four PNGs into `run/config/fml/`, and selects `cosmicdungeon` for both
`earlyLoadingScreenTheme` and `earlyWindowProvider` in `run/config/fml.toml`.
Modified existing files receive unique `.before-cosmic-*.bak` backups beside them.
Unrelated FML settings are preserved. Nothing is launched by this preparation task.

## Connected behavior

- Title: a dedicated client renderer displays the complete 1024 x 256 title and 512 x 64
  subtitle, scales them proportionally, and positions them above the native menu buttons.
  A narrow client-only mixin replaces just TitleScreen's logo draw call.
- Background: processResources copies the six authored faces to native Minecraft panorama
  paths. Native rotation and the Panorama Speed setting remain in control. The authored
  copies stay in the cosmicdungeon namespace; no PNG is altered by the integration.
- Splashes: processResources aliases the authored ten-line text file to the native path.
  Minecraft selects the phrase and honors Hide Splash Texts. Its date-specific holiday
  phrases remain native behavior.
- Music: only the `minecraft:music.menu` playlist is replaced, with a streamed reference
  to `cosmicdungeon:music/cd_menu_theme`. A client event handler shortens the menu delay
  to about one second under the default frequency setting, retains native Music/Master
  controls, and stops the menu track on world login. The Constant music-frequency option
  retains its native five-second spacing. In-world music definitions are unchanged.
- Startup: the FML 10.0.32 theme replaces Mojang's startup logo with Cosmic Dungeon and uses
  the authored progress bars. The dark haunted title appears over the approved shattered
  cathedral background, with charcoal letterboxing and pale status text. The inherited
  NeoForge fox, version and window icon remain, with an added
  "Powered by NeoForge" label. NeoForge carries this theme through the initial resource-load
  transition. Later resource-pack reload overlays retain Minecraft's existing behavior.

## Panorama preparation

Original screenshots: 1025 x 941. Remove exactly 42 pixels from each side, leaving
x=42, y=0, width=941, height=941. Preserve top/bottom. Every retained pixel was compared
against its source. Uniformly resize to 1024 x 1024 with System.Drawing HighQualityBicubic
and TileFlipXY edge handling. No color, exposure, rotation, warping or generated-content edits.

| Face | Source direction |
| --- | --- |
| panorama_0.png | North |
| panorama_1.png | East |
| panorama_2.png | South |
| panorama_3.png | West |
| panorama_4.png | Up |
| panorama_5.png | Down |

Cameron confirmed capture FOV=90 and explicitly requested activating these prepared images
for inspection. The offline cubemap preview shows some mismatched floor/ceiling joins.
Its cause is not established, and seamlessness has not passed. Originals, backup ZIP,
941-square masters and the diagnostic preview remain in the desktop asset kit.

## Authored resource inventory

Paths relative to `src/main/resources/assets/cosmicdungeon/`:

| Asset | Format / size |
| --- | --- |
| textures/gui/title/cd_minecraft.png | 1024 x 256 PNG |
| textures/gui/title/cd_edition.png | 512 x 64 PNG |
| textures/gui/loading/cd_loading_background.png | 1672 x 941 PNG |
| textures/gui/loading/cd_progress_bar_bg.png | 40 x 20 PNG |
| textures/gui/loading/cd_progress_bar_fg.png | 40 x 20 PNG |
| texts/splashes.txt | Ten UTF-8 phrases |
| sounds/music/cd_menu_theme.ogg | Stereo Vorbis, 44.1 kHz, 3:41 |
| textures/gui/title/background/panorama_0.png through panorama_5.png | Six 1024 x 1024 PNGs |

See [asset provenance](menu_branding_assets.json) for current hashes and the preserved original logo hashes.

## Validation and manual acceptance

Use `./gradlew build menuBrandingChecks` with Java 21 to verify the packaged assets, provider and resource aliases. Rendering, audio and panorama alignment require a client preview.

Do these checks in the client:

1. Watch startup: Cosmic Dungeon logo and authored progress bars; NeoForge fox/credit remains.
2. Inspect the title/subtitle and buttons at windowed/fullscreen sizes and your usual GUI scales.
3. Let the panorama turn; check wall seams and any visible floor/ceiling joins.
4. Reopen the title screen to inspect splash selection; test the Hide Splash Texts option.
5. Listen for your song, adjust Music/Master, enter a world, then disconnect.
   Confirm the menu song stops on login and returns in the menu.
6. Reload resources and return to the title screen; check for missing textures or audio.

## Development rollback

Restore the relevant `fml.toml.before-cosmic-*.bak` settings and theme files from the matching backup. The development preparation task reselects the custom theme on subsequent runs. Keep unrelated configuration and world files intact.

[Historical artwork and packaging changes](../releases/old-update-notes/guide-history.md)
