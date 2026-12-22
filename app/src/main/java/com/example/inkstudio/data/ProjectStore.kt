package com.example.inkstudio.data

import android.content.Context
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.model.LayerGroup
import com.example.inkstudio.model.MotionState
import com.example.inkstudio.model.PlaybackLoopMode
import com.example.inkstudio.model.SceneNode
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/** The persistent half of the timeline. Playback is never restored as running. */
@Serializable
data class MotionSnapshot(
    val durationMs: Long = 2400L,
    val currentTimeMs: Long = 0L,
    val bpm: Int = 120,
    val beatSnap: Boolean = false,
    val cutOnMotion: Boolean = false,
    val loop: Boolean = true,
    val loopMode: PlaybackLoopMode = PlaybackLoopMode.LOOP
) {
    fun toState(): MotionState {
        val effectiveMode = if (!loop && loopMode == PlaybackLoopMode.LOOP) {
            PlaybackLoopMode.ONCE
        } else {
            loopMode
        }
        return MotionState(
            isPlaying = false,
            currentTimeMs = currentTimeMs.coerceIn(0L, durationMs.coerceAtLeast(1L)),
            durationMs = durationMs.coerceAtLeast(1L),
            bpm = bpm,
            beatSnap = beatSnap,
            cutOnMotion = cutOnMotion,
            loop = effectiveMode != PlaybackLoopMode.ONCE,
            loopMode = effectiveMode
        )
    }

    companion object {
        fun from(state: MotionState): MotionSnapshot = MotionSnapshot(
            durationMs = state.durationMs,
            // Do not write the moving playhead on every frame; a paused frame is saved.
            currentTimeMs = if (state.isPlaying) 0L else state.currentTimeMs,
            bpm = state.bpm,
            beatSnap = state.beatSnap,
            cutOnMotion = state.cutOnMotion,
            loop = state.loopMode != PlaybackLoopMode.ONCE,
            loopMode = state.loopMode
        )
    }
}

/** The part of the editor that must survive a cold start. */
@Serializable
data class ProjectSnapshot(
    val nodes: List<SceneNode>,
    val artboards: List<Artboard>,
    val activeArtboardId: String,
    val tokens: DesignTokens,
    val groups: List<LayerGroup> = emptyList(),
    val motion: MotionSnapshot = MotionSnapshot()
)

object ProjectStore {
    private const val FILE_NAME = "project.json"
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(snapshot: ProjectSnapshot): String =
        json.encodeToString(ProjectSnapshot.serializer(), snapshot)

    fun decode(raw: String): ProjectSnapshot? =
        runCatching { json.decodeFromString(ProjectSnapshot.serializer(), raw) }.getOrNull()

    fun save(context: Context, snapshot: ProjectSnapshot) {
        val file = File(context.filesDir, FILE_NAME)
        val tmp = File(context.filesDir, "$FILE_NAME.tmp")
        runCatching {
            tmp.writeText(encode(snapshot))
            if (file.exists()) file.delete()
            tmp.renameTo(file)
        }
    }

    fun load(context: Context): ProjectSnapshot? {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return null
        return runCatching { decode(file.readText()) }.getOrNull()
    }
}
