package com.nasiwak.lifewallpaperengine.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nasiwak.lifewallpaperengine.data.WallpaperConfigStore
import com.nasiwak.lifewallpaperengine.model.WallpaperConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class WallpaperViewModel(application: Application) : AndroidViewModel(application) {
    private val _config = MutableStateFlow(WallpaperConfigStore.load(application))
    val config: StateFlow<WallpaperConfig> = _config.asStateFlow()

    fun update(transform: (WallpaperConfig) -> WallpaperConfig) {
        val updated = transform(_config.value)
        _config.value = updated
        viewModelScope.launch {
            WallpaperConfigStore.save(getApplication(), updated)
        }
    }
}
