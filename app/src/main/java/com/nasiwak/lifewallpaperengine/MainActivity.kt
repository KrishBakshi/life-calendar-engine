package com.nasiwak.lifewallpaperengine

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.nasiwak.lifewallpaperengine.ui.LifeWallpaperApp
import com.nasiwak.lifewallpaperengine.ui.WallpaperViewModel
import com.nasiwak.lifewallpaperengine.ui.theme.LifeWallpaperEngineTheme

class MainActivity : ComponentActivity() {
    private val viewModel: WallpaperViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LifeWallpaperEngineTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    LifeWallpaperApp(viewModel = viewModel)
                }
            }
        }
    }
}
