package com.liyifan.oneframe.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThumbnailFramePolicyTest {
    @Test
    fun unknownDurationTriesOnlyFirstSecond() {
        assertEquals(listOf(1_000_000L), ThumbnailFramePolicy.candidateTimesUs(0L))
    }

    @Test
    fun shortVideoClampsFirstSampleToEnd() {
        assertEquals(listOf(500_000L), ThumbnailFramePolicy.candidateTimesUs(500L))
    }

    @Test
    fun longVideoAddsFractionalSamplesInOrder() {
        assertEquals(
            listOf(1_000_000L, 10_000_000L, 30_000_000L, 50_000_000L, 70_000_000L),
            ThumbnailFramePolicy.candidateTimesUs(100_000L),
        )
    }

    @Test
    fun blackAndFlatFramesAreBlank() {
        assertTrue(ThumbnailFramePolicy.isBlankFrame(IntArray(144) { 4 }))
        assertTrue(ThumbnailFramePolicy.isBlankFrame(IntArray(144) { 90 }))
        assertTrue(ThumbnailFramePolicy.isBlankFrame(intArrayOf()))
    }

    @Test
    fun detailedFrameIsNotBlank() {
        val luma = IntArray(144) { if (it % 2 == 0) 30 else 200 }
        assertFalse(ThumbnailFramePolicy.isBlankFrame(luma))
    }
}
