package com.caelm.launcher

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CaelmLauncherScreen(
                onPlay = { cfg -> launchRust263(cfg) }
            )
        }
    }

    private fun launchRust263(cfg: RustPerformanceConfig) {
        val nativeEngine = File(applicationInfo.nativeLibraryDir, "libhorizon.so")
        if (!nativeEngine.exists()) {
            Toast.makeText(
                this,
                "libhorizon.so belum ada di jniLibs/arm64-v8a! Config tersimpan di caelm_rust_config.json",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val gameRoot = File(getExternalFilesDir(null), "caelm_26_3")
        val intent = Intent(this, android.app.NativeActivity::class.java).apply {
            putExtra("CAELM_CLIENT_VERSION", cfg.clientVersion)
            putExtra("CAELM_GAME_DIR", gameRoot.absolutePath)
            putExtra("CAELM_MODS_DIR", File(gameRoot, "mods").absolutePath)
            putExtra("CAELM_PACKS_DIR", File(gameRoot, "resourcepacks").absolutePath)
            putExtra("CAELM_SHADERS_DIR", File(gameRoot, "shaderpacks").absolutePath)
            putExtra("CAELM_ENTITY_CULLING", cfg.entityCulling)
            putExtra("CAELM_ENTITY_CULL_DIST", cfg.entityCullDistance)
            putExtra("CAELM_RENDER_DISTANCE", cfg.renderDistance)
            putExtra("CAELM_TARGET_FPS", cfg.targetFps)
        }
        startActivity(intent)
    }
}
