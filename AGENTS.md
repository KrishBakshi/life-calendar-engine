# AGENTS.md

## Project Purpose

This repository contains an Android app that generates lock-screen or home-screen wallpapers locally.

The current app is a Jetpack Compose Android application with local wallpaper rendering and scheduled wallpaper updates.

## Current Source Of Truth

- The Android app implementation under `app/` is the active product code.
- The `references/` directory is reference material only.
- Do not make the Android app depend on `references/` at runtime.
- If `references/` is removed, the Android app should still build and run.

## Wallpaper Scope

The intended wallpaper generation scope should match the base reference generator only unless the user explicitly asks otherwise.

Supported variants:

- `Life`
- `Year / Months`
- `Year / Days / Continuous`
- `Year / Days / Calendar`

Do not add extra generated text, overlays, plugins, decorations, or custom wallpaper content unless the user explicitly asks for them.

## Key Files

- `app/src/main/java/com/nasiwak/lifewallpaperengine/wallpaper/WallpaperSupport.kt`
  Renderer, wallpaper application, scheduling, and worker logic.
- `app/src/main/java/com/nasiwak/lifewallpaperengine/model/WallpaperConfig.kt`
  App config, wallpaper modes, and device catalog.
- `app/src/main/java/com/nasiwak/lifewallpaperengine/ui/WallpaperEditorScreen.kt`
  Main Compose editor UI.
- `app/src/main/java/com/nasiwak/lifewallpaperengine/ui/theme/Theme.kt`
  App color theme.
- `app/src/main/java/com/nasiwak/lifewallpaperengine/ui/theme/Type.kt`
  App typography.

## UI Guidance

- Keep wallpaper generation logic separate from editor UI styling.
- UI theme may evolve independently from wallpaper output.
- Current UI direction is monochrome with light mode and dark mode support.
- Prefer clean, restrained motion for controls such as dropdowns, toggles, and sliders.

## Device Handling

- Use the local Android device catalog in `WallpaperConfig.kt`.
- Device dimensions used for wallpaper rendering should come from the selected device profile, not from `references/` at runtime.

## Editing Rules

- Prefer targeted changes over broad rewrites.
- Preserve user changes if the worktree is dirty.
- When matching the original wallpaper output, compare against `references/` but implement the final logic in `app/`.
- If changing wallpaper rendering, avoid changing editor-only UI unless necessary.

## Build Notes

- The project uses Gradle with Kotlin DSL.
- Java/JDK 17 is required for the Android module.
- If Android Studio run configurations break, rebuild them after confirming Gradle sync and build success.

## Before Removing References

Before deleting `references/`, verify:

- no files under `app/` import or read from `references/`
- the app still builds successfully
- the user no longer needs the reference material for comparison
