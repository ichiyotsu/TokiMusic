# Codesign Android · Compose Gaussian runtime

The runtime is an importable source snapshot, with the real recorder and renderer used by TokiCanvas Test.11 (pinned source commit `2d4694c3c14af9abd57c4458e30f54ac847e4c93`), rather than a JSON-only theme or a translucent imitation. This module is currently Android only. The adapter is new code owned by Codesign; the separately licensed `renderer/` subtree is byte-for-byte the Test.11 renderer with its original [Apache-2.0 LICENSE](renderer/LICENSE) and [upstream and changes notice](renderer/README.md).

## Integrate as existing Kotlin source snapshot

Copy this directory's `src/main/kotlin/` into an app's existing Codesign source-set snapshot. Copy `renderer/` intact alongside that snapshot; do not distribute keys, app code or unrelated assets. The optional `src/test/kotlin/` is JUnit 4. These files can also be mounted as a source directory in an Android Compose application. No app-specific resources are needed.

Use the same compatible Android build tools as Canvas Test.11: Gradle 9.9.3, AGP 9.5.3 / Kotlin 2.5.0, Compose 1.13, compileSdk release 37 minor API level 2. The renderer is an included build. In the app's `settings.gradle.kts`, add JitPack **only** for the HaoZai000 dependencies, and substitute SoftGlass. Example (adjust the relative path to the copied renderer):

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io") { content { includeGroupByRegex("com\\.github\\.HaoZai000.*") } }
    }
}
includeBuild("tokiui/renderer") {
    dependencySubstitution {
        substitute(module("com.github.HaoZai000.SoftGlass:softglass")).using(project(":"))
    }
}
```

App dependencies:

```kotlin
implementation("com.github.HaoZai000.NexioUI:nexioui:0.2.2")
implementation("com.github.HaoZai000.SoftGlass:softglass:0.1.12")
```

The SoftGlass coordinate is substituted to the *same local source* as Canvas, not a potentially different upstream binary. NexioUI code remains Apache-2.0 and is a pinned external dependency. Source-only integrations that already have equivalent tools can reuse their build setup; confirm metadata compatibility before changing an unrelated plugin. The app owns its package, version, signing, permissions and content.

## Direct API

```kotlin
@Composable
fun Screen() {
    val backdrop = rememberCodesignBackdrop()
    val preset = CodesignGaussianPreset.forPercent(50)
    CompositionLocalProvider(LocalCodesignBackdrop provides backdrop) {
        Box(Modifier.fillMaxSize()) {
            // Full opaque content: attach the recorder BEFORE background.
            Box(Modifier.fillMaxSize()
                .codesignBackdropSource(backdrop)
                .background(MaterialTheme.colorScheme.surface)) {
                // scrolling body, images, text; never record chrome below
            }
            CodesignProgressiveBar(
                backdrop = backdrop,
                height = measuredTopHeight, // caller owns status/header extent
                tint = MaterialTheme.colorScheme.surface,
                modifier = Modifier.align(Alignment.TopCenter),
                preset = preset,
            )
            Box(Modifier.align(Alignment.BottomCenter)
                .codesignGlassSurface(backdrop, preset,
                    MaterialTheme.colorScheme.surface, RoundedCornerShape(50))) {
                // real controls; add rim and shadow once using Codesign tokens
            }
        }
    }
}
```

`codesignBackdropSource(backdrop, recordKey, mustRecord, alwaysRecord)` defaults to re-recording on actual content draw; it does not schedule a continuous frame loop. An optimization predicate must include real scroll/ image/ content/ route transitions and record-key changes; test before disabling default refresh. **Never mark a glass consumer as the source's descendant.** Glass layers must be siblings. Page-scoped overlays use the correct local page backdrop. This is especially important for settings, nested detail routes and search.

`CodesignProgressiveBar` defaults to the same NexioUI 0.2.2 native COUI gradient blur used by Canvas Test.11 homepage (`useFakeProgressiveBlur=true` refers to backend selection, not a flat imitation; this is a real two-pass sampled variable-radius Gaussian). Canvas Test.11 globally selects the same COUI branch for detail and main screens (AppMaterialSettings.progressiveBlurUseFake() returns true). Leave `detail=false` to match it exactly; `detail=true` is an optional AGSL alternative, not Test.11 default. Both use tint intensity .12, the original library fade profile and measured status/header extent supplied by the caller. This preserves the observed Canvas design instead of another abrupt opaque title plate. The top native radius profile follows NexioUI's 10.8dp reference, not the capsule presets. `nativeTop=false` selects the measurable full-coverage alternative with alpha mask over a real Gaussian layer. `edge=Bottom` uses a mirrored, measured coverage alternative from the same sampled surface; mask the overlay only, not text or controls. A solid/unavailable/p100 source uses an explicitly solid fallback, faded across the band. The caller provides a meaningful measured `coverage` fraction for that alternative, not a fixed viewport constant. Preserve explicit reduced-transparency policy in `canSample`. Original artwork glass is a separate product surface. Do not additionally fill an opaque background over chrome.

Canvas source references (design/integration only; no AGPL app source copied): [MainTopBar](https://github.com/ichiyotsu/TokiCanvas/blob/2d4694c3c14af9abd57c4458e30f54ac847e4c93/app/src/main/java/com/nexio/pixiv/ui/MainTopBar.kt), [CodesignChrome](https://github.com/ichiyotsu/TokiCanvas/blob/2d4694c3c14af9abd57c4458e30f54ac847e4c93/app/src/main/java/com/nexio/pixiv/ui/components/CodesignChrome.kt), [recorded root](https://github.com/ichiyotsu/TokiCanvas/blob/2d4694c3c14af9abd57c4458e30f54ac847e4c93/app/src/main/java/com/nexio/pixiv/ui/NexioPixivApp.kt), [renderer](https://github.com/ichiyotsu/TokiCanvas/tree/2d4694c3c14af9abd57c4458e30f54ac847e4c93/renderer). Upstream [NexioUI LICENSE](https://github.com/HaoZai000/NexioUI/blob/0.2.2/LICENSE), [SoftGlass LICENSE](https://github.com/HaoZai000/SoftGlass/blob/0.1.12/LICENSE). [Tokens and broader behavior](../../docs/Codesign-Gaussian-Dock.md).

The caller's app CI must compile the adapter with the exact included renderer and run tests; acceptance additionally requires actual screen sampling and scrolling on Android, both themes, native top/secondary pages, IME and bottom dock, reduced transparency and all four levels. A compiler pass cannot guarantee visual equality or FPS.
