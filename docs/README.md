# The Museum of the Early 21st Century

A PICO spatial app that shows a small collection of everyday objects from the 2020s:
the things ordinary people carried, charged, queued for and then threw away.

## Guides

- [1 – Gallery and Living Room](1-gallery.md): a flat gallery window, 3D exhibit volumes,
  and a Living Room scene built in the Spatial Editor
- [2 – The VR Museum](2-vr.md): a full VR stage with teleporting, an astronaut tour guide,
  and a low-gravity button
- [3 – Time Travel](3-mr.md): a mixed-reality stage that scans your real room and lets you
  place exhibits in it, until the astronaut drops by

## Requirements

- A PICO headset or the PICO emulator running PICO OS 6
- Android Studio with its bundled JDK (the build needs Java 17 or newer)
- PICO Spatial SDK 6.0.0 (set in `gradle/libs.versions.toml`) and the Spatial Editor,
  which the `editor-asset` module uses to pack the 3D scenes

## Project layout

| Folder | What is in it |
|---|---|
| `app/src/main/java/.../museum` | The app. `Main.kt` declares every window and stage |
| `app/src/main/java/.../ecs` | Entity Component System code: custom components and the systems that drive them |
| `app/src/main/java/.../ui` | The Compose screens, one package per experience |
| `app/src/main/assets` | 3D models (`.glb`), sounds and video loaded at runtime |
| `editor-asset/src/main/res3d/SpatialPackContent` | The Spatial Editor project: scenes (`.usda`) and their assets (`.usdz`) |
| `docs` | These guides |
