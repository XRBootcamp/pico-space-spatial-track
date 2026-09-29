package uk.co.controlz.pico.museum.ecs

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.resource.AssetBundle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Everything built in the Spatial Editor (the `editor-asset` module) is packed into a single
 * asset bundle. Each scene in the editor project (for example `LivingRoom.usda`) can be
 * loaded from that bundle by its name.
 */
private const val EDITOR_BUNDLE_URI = "asset://editor-asset.bundle"

/** Opens the editor bundle. Close it when the scene that uses it goes away. */
internal suspend fun loadEditorBundle(): AssetBundle =
    withContext(Dispatchers.IO) { AssetBundle.load(EDITOR_BUNDLE_URI) }

/** Loads the scene called [sceneName] (the .usda file name without the extension). */
internal suspend fun AssetBundle.loadScene(sceneName: String): Entity =
    withContext(Dispatchers.IO) { loadModel(sceneName) }
