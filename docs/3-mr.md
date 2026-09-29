# 3 – Time Travel (Mixed Reality)

"Time Travel" brings the collection into the visitor's own room. The real room stays
visible (passthrough), the headset scans it for the floor, walls, tables and door, and
the visitor places exhibits around the room as if a museum from the future had arrived.

## Choosing exhibits

![The collection picker](images/3-mr-collection.png)

A **mixed** stage keeps the real world visible. Opening it also opens a small picker
window listing the exhibits:

```kotlin
spatialNavigator.openStage(id = STAGE_TIME_TRAVEL_ID, style = StageStyle.Mixed)
```

While the room is being scanned, the picker shows "Scanning your room". Exhibits can be
chosen once the floor has been found. The picker is a separate window with its own
Compose content, so it talks to the stage through a small shared object
(`TimeTravelSelection`) rather than through parameters.

**PICO features used**
- `Stage` with `StageStyle.Mixed` opens a stage that keeps passthrough on
  (`TimeTravelSetup.kt`, `Navigator.kt`).
- A planar `WindowContainer` for the picker, opened and closed by the stage. It is
  minimised with `minimizeWindowContainer` while an exhibit is being carried, so it isn't
  in the way (`TimeTravelStage.kt`).

## Scanning the room

The headset recognises flat surfaces in the room and tells the app what each one is:
floor, wall, table, door and so on. Nothing is shown for this. The app uses the
labels behind the scenes to decide which surface gets a plinth (the floor), where exhibits
can stand (level surfaces, but not the ceiling), and where the way out is (the door).

Each surface is recreated in the scene as an invisible entity that:

- can be **pointed at**, because it has a collider;
- **hides virtual objects behind it**: an *occluder* material makes a real wall or sofa
  correctly cover an exhibit placed behind it.

The only surface that is drawn is the **door**: it is tinted and outlined so the visitor
can find the way out, and an "Exit" label appears while they point at it. In a room where
no door is found, nothing is drawn at all.

**PICO features used**
- **Plane tracking** (`com.pico.spatial.sense`): `PlaneTrackingManager.subscribeAnchorUpdate`
  reports each plane as a `PlaneAnchor` with its outline, orientation and semantic label
  (`SemanticLabelType`), in `PlaneScanning.kt` and `Surfaces.kt`.
- `MeshResource.loadFromPlaneAnchor` builds a mesh of the plane's exact outline.
- **Occlusion material** comes from the Spatial Editor: `TimeTravel.usda` contains only an
  `Occluder` material built from an occlusion surface shader. The app loads it by path
  with `loadMaterial("TimeTravel/Root/Occluder")`.
- `InteractableComponent` and `HoverEffectComponent` make the door clickable and
  highlight it when pointed at.

## Placing exhibits

![Placing exhibits](images/3-mr-place-exhibits.png)

Pick an exhibit and it follows the pointer as a see-through "ghost":

- pointed at the **floor**, it stands on a marble plinth;
- pointed at a **table**, it stands straight on the table, like the smart speaker above;
- it turns **red** where it won't fit (under a shelf, or inside another exhibit).

Pull the trigger, or pinch thumb and finger together, to place it; press B or Y to
cancel. Pick a placed exhibit again to move it.

**PICO features used**
- **Controller and hand tracking** (`com.pico.spatial.tracking`):
  - `ControllerTrackingProvider` gives the controller pose, and a
    `ControllerActionListener` reports the trigger and buttons (`Trigger.kt`).
  - Without a controller, `HandTrackingProvider` gives hand joints. The pointer runs from
    the shoulder through the index knuckle (`Pointer.kt`), and a thumb-to-index pinch
    places the exhibit (`Pinch.kt`).
  - `HMDTrackingProvider` gives the head pose.
- **Physics queries**:
  - `scene.rayCast` finds which surface is being pointed at (`Aim.kt`).
  - `scene.convexCast` sweeps a box upward to check there is room above the spot.
- `OpacityControllerComponent` makes the ghost see-through, and material swapping shows
  the red "blocked" tint (`Placement.kt`).
- Once placed, a `CollisionComponent` stops other exhibits being placed inside it.

## The astronaut visits

![The astronaut](images/3-mr-astronaut.png)

Once three exhibits stand on plinths, the astronaut from the VR museum walks in through
the room's door. They switch gravity off, run to each exhibit in turn, and shove it off
its plinth, then run back out.

**PICO features used**
- **Reusing VR code**: the same astronaut model, animations and gravity toggle as the
  museum, now with Run and Push animation clips (`Astronaut.kt`, `AstronautVisit.kt`).
- **Obstacle avoidance**: `scene.rayCast` at chest height; if a wall, table or plinth is
  in the way, the astronaut tries turning 30°, 60° or 90° either side.
- **Physics**: a shoved exhibit gets a `RigidBodyComponent` and a push, then tumbles in
  low gravity and bumps into the real room's surfaces through their colliders.
- **Spatial audio**: a "push" sound plays from each exhibit as it is knocked over.

## Leaving

Click the highlighted door (an "Exit" label appears when you point at it), or press
**Leave the Room** in the picker. The stage closes, the picker closes with it, and the
main window comes back.
