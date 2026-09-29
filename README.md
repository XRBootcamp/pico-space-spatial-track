# The Museum of the Early 21st Century

A PICO spatial app, built with the PICO Spatial SDK, that presents a collection of
everyday objects from the 2020s: the things ordinary people carried, charged, queued
for and then threw away.

![The gallery with exhibit volumes](docs/images/1-volumetric-windows.png)

Browse the collection in a floating gallery window, pull any exhibit out into its own
3D volume, and step into a small Living Room where the exhibits come to life: the rocket
launches, the robot vacuum patrols and the TV plays when you press the remote.

Then enter the full VR museum hall: teleport between the display cases, follow the
astronaut tour guide, and press the button you were told not to push.

Or bring the collection home with Time Travel: the headset scans your real room, and you
stand exhibits on plinths on your floor or straight onto your tables, until the astronaut
turns up to knock them over.

## Getting started

You need:

- a PICO headset or the PICO emulator running PICO OS 6
- Android Studio (use its bundled JDK; the build needs Java 17 or newer)
- the PICO Spatial SDK 6.0.0 tools, including the Spatial Editor

Then:

1. Open the project folder in Android Studio and wait for the Gradle sync to finish.
2. Connect the headset with a USB cable, or start the PICO emulator.
3. Choose the headset or emulator in the device list in the toolbar.
4. Press **Run** (the green ▶ button). Android Studio builds the app, installs it and
   starts it on the device.

The 3D scenes live in the Spatial Editor project at
`editor-asset/src/main/res3d/SpatialPackContent`. Open that folder in the Spatial Editor
to view or change them; they are packed into the app automatically at build time.

## Learn more

The [docs](docs/README.md) walk through each part of the app and the PICO features
it uses.

## Credits

The 3D models, sounds and media made by others are credited in [CREDITS.md](CREDITS.md).
