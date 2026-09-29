# 1 – Gallery and Living Room

The collection is shown without taking the visitor out of their surroundings.
Everything lives in windows that float in the room. There are three kinds of window:

1. a **flat window** for the home page and the gallery,
2. a **volume** for looking at one exhibit in 3D,
3. a **volume** containing a small Living Room scene built in the Spatial Editor,
   where the exhibits can be switched on.

## The home page

![Home page](images/1-home-screen.png)

The app opens with a single flat window. PICO calls a window a **WindowContainer**; the
one that opens at launch is the *default* window container, and its size and style are
set in `AndroidManifest.xml`:

```xml
<meta-data android:name="pico.spatial.windowcontainer.id" android:value="SpatialMuseumWindowContainer"/>
<meta-data android:name="pico.spatial.windowcontainer.defaultsize" android:value="1280x704" />
```

Its content is ordinary Jetpack Compose. `Main.kt` declares it, and then asks each
feature to declare its own windows:

```kotlin
fun mainApp(scope: SpatialAppScope) = with(scope) {
    addMainWindow()     // DefaultWindowContainer { PicoTheme { Navigator() } }
    addExhibitVolume()
    addLivingRoom()
}
```

**PICO features used**
- `SpatialApplication` → `launch(::mainApp)` starts the spatial app.
- `DefaultWindowContainer` plus the manifest `meta-data` describe the launch window.
- `PicoTheme` and the PICO design components (`Button`, `Text`) give the standard PICO look.

## The gallery

![Gallery](images/1-gallery-view.png)

"Enter the Gallery" switches the flat window to a grid of exhibits. The plaque on the right
shows a **real 3D model inside the flat window**. It pops out of the panel, and it can be
turned by dragging it with a hand or controller.

**PICO features used**
- `SpatialModelView` shows a `.glb` model from `assets/` inside a 2D layout.
  `requiredDepth` gives it room to stick out of the window.
- `detectSpatialDragGesture` and `rotate3D` let the visitor turn the model
  (`ExhibitPlaque.kt`).
- `LocalPhysicalLengthConverter` converts the drag distance from dp to metres.
- `spatialHoverEffect`, `controllerHapticFeedback` and `vibrantEffect` handle hover
  highlights, controller buzz and the frosted "vibrant" backgrounds (`ExhibitCard.kt`).
- `TitleBar` is the PICO title bar with a back button.

## Exhibit volumes

![Volumetric windows](images/1-volumetric-windows.png)

"Inspect Model" opens the exhibit in its own **volume**, a window with depth, so the
model stands in the room at full size. Several can be open at once: the exhibit id is
used as the window's tag, so each exhibit gets its own volume. The toolbar button
switches on a slow turntable rotation.

```kotlin
WindowContainer(
    id = WINDOW_CONTAINER_EXHIBIT_VOLUME_ID,
    form = Form.Volumetric,          // has depth, unlike a flat window
    worldScale = WorldScale.Fixed,   // real size, gets smaller with distance
    ...
)
```

**PICO features used**
- `WindowContainer` with `Form.Volumetric`, `WorldScale.Fixed` and `windowConstraints`
  (`ExhibitVolumeSetup.kt`).
- `LocalSpatialNavigator` → `openWindowContainer(id, tag, bundle)` opens a volume and
  passes the exhibit id to it in a `Bundle` (`GalleryScreen.kt`).
- `SpatialView` hosts 3D **entities** inside Compose. `Entity.loadSuspend` loads the `.glb`.
- **ECS (Entity Component System)**: `RotationComponent` holds the data and
  `RotationSystem` turns the model every frame. Systems are registered with
  `registerSystem<RotationSystem>()`.
- `Toolbar` and `ToggleIconButton` form the floating toolbar attached to the volume.

## The Living Room

![Living Room](images/1-living-room.png)

"Enter Room" opens a volume containing a furnished room that was **built in the Spatial
Editor** (`editor-asset/.../Sources/Scenes/LivingRoom.usda`). Tap an exhibit to open its
plaque on a panel floating above it, then press **Activate** to see it do something:

| Exhibit | What happens | How |
|---|---|---|
| Rocket | Engine sound, smoke, launches out of the room | `LaunchComponent` / `LaunchSystem`, particles |
| Robot vacuum | Drives around the room bumping into things | `PatrolComponent` / `PatrolSystem` following `WaypointComponent` markers |
| Fidget spinner | Spins | `SpinComponent` / `SpinSystem` |
| Remote control | Plays a video on the TV | `VideoPlayerComponent` on the entity tagged with `ScreenComponent` |
| Prime box, smartwatch, quencher, scooter | Play their built-in animation with sound | `getAnimationResources()` / `playAnimation()` |
| Smart speaker, router | Spatial sound (plus router particles) | `playAudio()` on the exhibit entity |

The room can be resized, and the model is scaled to fit the volume.

**PICO features used**
- **Spatial Editor and `editor-asset`**: the editor project is packed into
  `editor-asset.bundle` at build time. The app loads a scene by name with
  `AssetBundle.load(...)` and `loadModel("LivingRoom")` (`ecs/EditorScenes.kt`).
- **Custom components in the editor**: classes marked `@JsonType` with `@JsonField`
  properties (for example `ExhibitComponent`) are declared in
  `SpatialPackContent/.Component/component.json`. They can then be added to entities in
  the editor, and are filled in when the scene loads. Each one must also be registered
  with `registerComponent<...>()` (`LivingRoomSetup.kt`).
- `detectSpatialTapGesture` with `TargetEntity.hit(room)` finds which entity was tapped.
- **Attachment panels**: `SpatialView(attachments = { AttachmentPanel(...) })` places a
  Compose panel in 3D space. `LookAtComponent` keeps it facing the visitor
  (`ecs/EntityFacing.kt`).
- **Spatial audio**: `AudioResource.load` and `entity.playAudio`, so the sound comes from
  the object.
- **Animation**: animation clips baked into the USD models, played with `playAnimation`.
- **Particles**: `ParticleComponent.isEmitting`, set up in the editor.
- **Video**: `CypressMediaPlayer`, a video panel mesh (`MeshResource.createVideoPanel`)
  and `VideoPlayerComponent`.

## Also worth knowing

- **3D app icon**: `icon.3d.list` / `icon.sdf.list` in the manifest give the app a layered
  3D icon in the PICO launcher.
- **Android Studio previews** work for the flat screens. The spatial parts (3D model
  views, `LocalSpatialNavigator`, `LocalPhysicalLengthConverter`) only exist on a headset
  or the emulator, so the previews call the stateless composables and skip the 3D view
  (`LocalInspectionMode`).
