package com.example

import com.example.data.model.Clip
import com.example.data.model.FilterPreset
import com.example.data.model.MediaType
import com.example.data.model.Project
import com.example.data.model.TextOverlay
import com.example.ui.state.EditorAction
import com.example.ui.state.reduceProject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class EditorReducerTest {

    private fun sampleClip(id: String, durationMs: Long = 10_000L) = Clip(
        id = id,
        uri = "content://media/$id",
        displayName = "$id.mp4",
        mediaType = MediaType.VIDEO,
        sourceDurationMs = durationMs
    )

    @Test
    fun splitClip_splitsIntoTwoContiguousHalves() {
        val project = Project(name = "Test", clips = listOf(sampleClip("c1", 10_000L)))
        val next = reduceProject(project, EditorAction.SplitClipAt(4_000L))
        assertNotNull(next)
        assertEquals(2, next!!.clips.size)
        assertEquals(0L, next.clips[0].trimStartMs)
        assertEquals(4_000L, next.clips[0].trimEndMs)
        assertEquals(4_000L, next.clips[1].trimStartMs)
        assertEquals(10_000L, next.clips[1].trimEndMs)
    }

    @Test
    fun speedAndTrim_updateEffectiveDuration() {
        val project = Project(name = "Test", clips = listOf(sampleClip("c1", 10_000L)))
        val trimmed = reduceProject(project, EditorAction.TrimClip("c1", 2_000L, 8_000L))!!
        val spedUp = reduceProject(trimmed, EditorAction.SetClipSpeed("c1", 2f))!!
        assertEquals(3_000L, spedUp.totalDurationMs)
    }

    @Test
    fun filterAndTextOverlay_applyToProject() {
        val project = Project(name = "Test", clips = listOf(sampleClip("c1")))
        val filtered = reduceProject(project, EditorAction.SetFilter(FilterPreset.VIVID))!!
        val withText = reduceProject(
            filtered,
            EditorAction.AddTextOverlay(TextOverlay(id = "t1", text = "Hello"))
        )!!
        assertEquals(FilterPreset.VIVID, withText.activeFilter)
        assertEquals(1, withText.textOverlays.size)
    }
}
