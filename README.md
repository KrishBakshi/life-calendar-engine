# Life Wallpaper Engine

Android app scaffold for a locally rendered wallpaper engine based on the reference material in `references/remainders`.

## What it includes

- `Year / Months` wallpaper based on the reference month-grid layout
- `Year / Days` wallpaper based on the reference continuous/calendar day-grid layout
- `Life / 4160 weeks` wallpaper based on the reference life-progress layout
- Built-in customizable overlays inspired by the reference plugins:
  - daily quote
  - moon phase
  - habit tracker
- Scheduled wallpaper refresh using `WorkManager`
- Wallpaper application to home screen, lock screen, or both

## Project layout

- [`app/src/main/java/com/nasiwak/lifewallpaperengine/ui/WallpaperEditorScreen.kt`](/Users/nasiwakmac/wrk/life-caleneder-engine/app/src/main/java/com/nasiwak/lifewallpaperengine/ui/WallpaperEditorScreen.kt)
  Compose editor and preview UI
- [`app/src/main/java/com/nasiwak/lifewallpaperengine/wallpaper/WallpaperSupport.kt`](/Users/nasiwakmac/wrk/life-caleneder-engine/app/src/main/java/com/nasiwak/lifewallpaperengine/wallpaper/WallpaperSupport.kt)
  Renderer, wallpaper apply flow, worker, and rescheduling receiver
- [`app/src/main/java/com/nasiwak/lifewallpaperengine/model/WallpaperConfig.kt`](/Users/nasiwakmac/wrk/life-caleneder-engine/app/src/main/java/com/nasiwak/lifewallpaperengine/model/WallpaperConfig.kt)
  Wallpaper modes, presets, and persistent configuration model

## Notes

- This workspace does not have Java or Gradle installed, so the project was scaffolded but not compiled here.
- Open the folder in Android Studio, let it install the Android SDK/tooling, then sync the Gradle project.
