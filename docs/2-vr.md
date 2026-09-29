# 2 – The VR Museum

"Enter the Exhibition" replaces the visitor's surroundings with a whole museum hall, built
in the Spatial Editor (`editor-asset/.../Sources/Scenes/Museum.usda`). The main window
is tucked away while the visitor walks around, and comes back when they leave.

## Entering the museum

![The museum hall](images/2-museum.png)

A full-surroundings experience like this is called a **Stage** in PICO. A stage is
declared next to the windows, and opened from the home page with a style:

```kotlin
Stage(id = STAGE_EXHIBITION_ID) { PicoTheme { ExhibitionStage() } }

spatialNavigator.openStage(id = STAGE_EXHIBITION_ID, style = StageStyle.Full)
```

`StageStyle.Full` hides the real room completely (VR). When the stage opens, the gallery
volumes are closed and the main window is minimised.

The hall is lit by an image-based light (`ibl.ktx`), a panorama that gives the models
realistic reflections and shading.

An astronaut tour guide walks from exhibit to exhibit. At each stop they turn to face
the case, play a short narration from that spot, and move on.

**PICO features used**
- `Stage` and `openStage(..., StageStyle.Full)` open a fully immersive scene
  (`ExhibitionSetup.kt`, `Navigator.kt`).
- `minimizeWindowContainer` / `restoreWindowContainer` hide the main window while the
  stage is open and bring it back afterwards (`ui/stage/StageWindows.kt`).
- `StageEnvironmentLightingComponent` with `ImageBasedLightSource` lights the scene
  from a panorama (`ExhibitionStage.kt`).
- **Skeletal animation**: the astronaut's Walk, Idle and Death clips from
  `astronaut.glb`, cross-faded with `AnimationPlayConfig` (`PatrolAnimator.kt`).
- **ECS reused from the Living Room**: the same `PatrolComponent` / `PatrolSystem` that
  drives the robot vacuum walks the astronaut along `WaypointComponent` markers placed in
  the editor. Each marker's `audio` field names its narration file.
- **Spatial audio** is played from each waypoint marker, so the narration comes from
  the exhibit being described (`PatrolNarrator.kt`).

## Moving around

The museum is much bigger than most living rooms, so the visitor can:

- **teleport**: point at the floor and click, and they are moved to that spot;
- **snap-turn**: flick the thumbstick left or right to turn 30°.

In a full stage the visitor's real position can't be changed, so instead the museum
is moved and turned around them (`TeleportSystem.kt`). Only entities marked with a
`FloorComponent` in the editor can be teleported onto.

**PICO features used**
- `detectSpatialPointerEvent` reports where the controller ray hit and which entity it hit.
  `LocalPhysicalLengthConverter` turns the hit position into metres.
- `HMDTrackingProvider` gives the head position, and `ControllerTrackingProvider` gives
  controller poses and thumbstick values (`VisitorTracking.kt`).
- Custom editor components (`TeleportComponent`, `FloorComponent`), configured in the
  Spatial Editor and driven by a system.

## The "Don't Push" button

![Low gravity](images/2-museum-gravity.png)

On the far wall is a big red button. Pressing it switches the hall to low gravity:
every exhibit drifts up out of its case, and the astronaut is knocked flat.
While gravity is low, clicking an exhibit pushes it away in the direction the
controller points. Press the button again to bring gravity back.

![The rocket floating through the ceiling](images/2-museum-rocket.png)

Some exhibits drift a long way; the Saturn V has been known to leave through the ceiling.

**PICO features used**
- **Physics**: `PhysicsWorldComponent.gravity` sets the gravity for the whole stage
  (`GravityToggle.kt`).
- `RigidBodyComponent` and collision shapes are set up on the exhibits in the editor.
- Pushes are applied with `PhysicsVelocityComponent`. A short switch to
  `RigidBodyMode.KINEMATIC` and back wakes a resting body first (`ImpulseComponent.kt`,
  `ImpulseSystem.kt`).
- A small ECS system animates the button squashing when pressed (`GravityButtonSystem.kt`).

## Leaving

![The exit](images/2-museum-exit.png)

Click the exit door to leave. The stage closes and the main window returns to where it was.

**PICO features used**
- `ExitComponent` marks the door in the editor. The click handler walks up from the hit
  entity to find it (`findComponentInAncestors`).
- `closeStage()` closes the stage, and `restoreWindowContainer` brings the main window back.
