package com.stc.common.ui

import com.stc.common.ui.sync.StcSyncDecision
import com.stc.common.ui.sync.StcSyncVersionEngine
import com.stc.common.ui.sync.StcVersionedMeta
import org.junit.Assert.assertEquals
import org.junit.Test

class StcSyncVersionEngineTest {

    @Test
    fun `fast-forward pull when only remote advanced beyond baseRevision`() {
        val local = StcVersionedMeta(revision = 4L, lastModified = 1000L, hasProgress = true, contentHash = "hash-a")
        val remote = StcVersionedMeta(revision = 9L, lastModified = 2000L, hasProgress = true, contentHash = "hash-b")

        val res = StcSyncVersionEngine.decide(local, remote, baseRevision = 4L, lastSyncedAt = 1000L)
        assertEquals(StcSyncDecision.PULL_REMOTE, res.decision)
    }

    @Test
    fun `fast-forward push when only local advanced beyond baseRevision`() {
        val local = StcVersionedMeta(revision = 7L, lastModified = 3000L, hasProgress = true, contentHash = "hash-b")
        val remote = StcVersionedMeta(revision = 4L, lastModified = 1000L, hasProgress = true, contentHash = "hash-a")

        val res = StcSyncVersionEngine.decide(local, remote, baseRevision = 4L, lastSyncedAt = 1000L)
        assertEquals(StcSyncDecision.PUSH_LOCAL, res.decision)
    }

    @Test
    fun `detects conflict when both devices advanced beyond baseRevision with different boards`() {
        val local = StcVersionedMeta(revision = 5L, lastModified = 5000L, hasProgress = true, contentHash = "hash-phone")
        val remote = StcVersionedMeta(revision = 12L, lastModified = 4000L, hasProgress = true, contentHash = "hash-tablet")

        val res = StcSyncVersionEngine.decide(local, remote, baseRevision = 4L, lastSyncedAt = 1000L)
        assertEquals(StcSyncDecision.CONFLICT, res.decision)
    }

    @Test
    fun `auto-converges when both edited but produced identical board content`() {
        val local = StcVersionedMeta(revision = 5L, lastModified = 5000L, hasProgress = true, contentHash = "same")
        val remote = StcVersionedMeta(revision = 8L, lastModified = 4000L, hasProgress = true, contentHash = "same")

        val res = StcSyncVersionEngine.decide(local, remote, baseRevision = 4L, lastSyncedAt = 1000L)
        assertEquals(StcSyncDecision.PULL_REMOTE, res.decision)
    }

    @Test
    fun `auto-pulls remote when local is untouched and not explicitly reset`() {
        val local = StcVersionedMeta(revision = 1L, lastModified = 5000L, hasProgress = false, contentHash = "empty")
        val remote = StcVersionedMeta(revision = 10L, lastModified = 4000L, hasProgress = true, contentHash = "tablet")

        val res = StcSyncVersionEngine.decide(local, remote, baseRevision = 0L, lastSyncedAt = 0L)
        assertEquals(StcSyncDecision.PULL_REMOTE, res.decision)
    }

    @Test
    fun `completed remote beats incomplete local unless explicitly reset`() {
        val local = StcVersionedMeta(revision = 20L, lastModified = 9000L, isCompleted = false, hasProgress = true, contentHash = "a")
        val remote = StcVersionedMeta(revision = 15L, lastModified = 8000L, isCompleted = true, hasProgress = true, contentHash = "b")

        val res = StcSyncVersionEngine.decide(local, remote, baseRevision = 10L, lastSyncedAt = 5000L)
        assertEquals(StcSyncDecision.MERGE_AND_PUSH, res.decision)
    }

    @Test
    fun `legacy v0 devices with diverging progress trigger conflict instead of silent overwrite`() {
        val local = StcVersionedMeta(revision = 0L, lastModified = 5000L, hasProgress = true, contentHash = "phone")
        val remote = StcVersionedMeta(revision = 0L, lastModified = 4000L, hasProgress = true, contentHash = "tablet")

        val res = StcSyncVersionEngine.decide(local, remote, baseRevision = 0L, lastSyncedAt = 1000L)
        assertEquals(StcSyncDecision.CONFLICT, res.decision)
    }
}
