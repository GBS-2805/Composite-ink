package com.example.inkstudio

import android.app.Application
import com.example.inkstudio.data.KitsRepository
import com.example.inkstudio.data.ProjectSnapshot
import com.example.inkstudio.data.ProjectStore

/**
 * Pins the classic one-board starter ("My first board", 402 x 874) for a
 * ViewModel test. A clean debug install now opens the UI-pages default file
 * (`DefaultUiPages`), so tests about the classic starter save it first.
 */
object StarterFixture {
    fun pin(app: Application) {
        val preset = KitsRepository.ARTBOARD_PRESETS.first()
        val nodes = KitsRepository.createInitialScene(KitsRepository.STARTER_TOKENS)
            .map { it.copy(artboardId = preset.id) }
        ProjectStore.save(
            app,
            ProjectSnapshot(
                nodes = nodes,
                artboards = listOf(preset),
                activeArtboardId = preset.id,
                tokens = KitsRepository.STARTER_TOKENS
            )
        )
    }
}
