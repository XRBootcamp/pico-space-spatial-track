package uk.co.controlz.pico.museum.ui

import com.pico.spatial.ui.geometry.Offset3D
import com.pico.spatial.ui.platform.LengthUnit
import com.pico.spatial.ui.platform.PhysicalLengthConverter

internal fun PhysicalLengthConverter.toMeters(offset: Offset3D): Offset3D = Offset3D(
    dpToLength(offset.x.toDp(), LengthUnit.Meters),
    dpToLength(offset.y.toDp(), LengthUnit.Meters),
    dpToLength(offset.z.toDp(), LengthUnit.Meters)
)
