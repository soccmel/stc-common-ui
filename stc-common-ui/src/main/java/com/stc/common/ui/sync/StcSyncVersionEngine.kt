package com.stc.common.ui.sync

/**
 * Outcome of comparing a local puzzle/item state against a remote cloud copy.
 */
enum class StcSyncDecision {
    NO_OP,
    PULL_REMOTE,
    PUSH_LOCAL,
    MERGE_AND_PUSH,
    CONFLICT
}

/**
 * App-agnostic version & progress metadata for a syncable item (e.g. Sudoku or Cryptic puzzle).
 */
data class StcVersionedMeta(
    val revision: Long = 0L,
    val lastModified: Long = 0L,
    val deviceName: String = "",
    val isCompleted: Boolean = false,
    val explicitlyResetAt: Long? = null,
    val hasProgress: Boolean = false,
    /** Deterministic hash of the meaningful user-entered state (digits/letters/marks/colours). */
    val contentHash: String = ""
)

data class StcSyncResolution(
    val decision: StcSyncDecision,
    val reason: String
)

/**
 * Deterministic optimistic-concurrency & conflict-detection engine shared across STC puzzle apps.
 *
 * Uses monotonic [StcVersionedMeta.revision] numbers compared against the last synced
 * [baseRevision] so device clock skew or view-only opens can never silently clobber
 * progress from another device.
 */
object StcSyncVersionEngine {

    fun decide(
        local: StcVersionedMeta,
        remote: StcVersionedMeta,
        baseRevision: Long = 0L,
        lastSyncedAt: Long = 0L
    ): StcSyncResolution {
        // 1. Completion protection: never overwrite completed=true with incomplete unless explicitly reset
        if (local.isCompleted && !remote.isCompleted) {
            val remoteExplicitlyReset = remote.explicitlyResetAt != null &&
                remote.explicitlyResetAt > local.lastModified
            if (remoteExplicitlyReset) {
                return StcSyncResolution(
                    decision = StcSyncDecision.PULL_REMOTE,
                    reason = "Remote was explicitly reset after local completion"
                )
            }
            val needsBump = remote.revision >= local.revision || remote.lastModified >= local.lastModified
            return StcSyncResolution(
                decision = if (needsBump) StcSyncDecision.MERGE_AND_PUSH else StcSyncDecision.PUSH_LOCAL,
                reason = "Preserving completed local state over incomplete remote state"
            )
        }

        if (remote.isCompleted && !local.isCompleted) {
            val localExplicitlyReset = local.explicitlyResetAt != null &&
                local.explicitlyResetAt > remote.lastModified
            if (localExplicitlyReset) {
                val needsBump = remote.revision >= local.revision || remote.lastModified >= local.lastModified
                return StcSyncResolution(
                    decision = if (needsBump) StcSyncDecision.MERGE_AND_PUSH else StcSyncDecision.PUSH_LOCAL,
                    reason = "Local was explicitly reset after remote completion"
                )
            }
            val needsBump = local.revision >= remote.revision || local.lastModified >= remote.lastModified
            return StcSyncResolution(
                decision = if (needsBump) StcSyncDecision.MERGE_AND_PUSH else StcSyncDecision.PULL_REMOTE,
                reason = "Preserving completed remote state over incomplete local state"
            )
        }

        // 2. Identical content hash -> safe automatic convergence, never bother the user
        val sameContent = local.contentHash.isNotBlank() && local.contentHash == remote.contentHash
        if (sameContent) {
            return when {
                remote.revision > local.revision -> StcSyncResolution(
                    decision = StcSyncDecision.PULL_REMOTE,
                    reason = "Identical board content; aligning to higher remote revision"
                )
                local.revision > remote.revision -> StcSyncResolution(
                    decision = StcSyncDecision.PUSH_LOCAL,
                    reason = "Identical board content; aligning to higher local revision"
                )
                remote.lastModified > local.lastModified -> StcSyncResolution(
                    decision = StcSyncDecision.PULL_REMOTE,
                    reason = "Identical board content; aligning metadata to remote"
                )
                local.lastModified > remote.lastModified -> StcSyncResolution(
                    decision = StcSyncDecision.PUSH_LOCAL,
                    reason = "Identical board content; aligning metadata to local"
                )
                else -> StcSyncResolution(
                    decision = StcSyncDecision.NO_OP,
                    reason = "Already in sync"
                )
            }
        }

        // 3. Versioned optimistic concurrency path (at least one side or base carries a revision)
        val hasVersionInfo = local.revision > 0L || remote.revision > 0L || baseRevision > 0L
        if (hasVersionInfo) {
            val localEdited = local.revision > baseRevision ||
                (local.revision == 0L && lastSyncedAt > 0L && local.lastModified > lastSyncedAt)
            val remoteEdited = remote.revision > baseRevision ||
                (remote.revision == 0L && lastSyncedAt > 0L && remote.lastModified > lastSyncedAt)

            return when {
                localEdited && !remoteEdited -> StcSyncResolution(
                    decision = StcSyncDecision.PUSH_LOCAL,
                    reason = "Fast-forward push (only local changed since revision $baseRevision)"
                )
                !localEdited && remoteEdited -> StcSyncResolution(
                    decision = StcSyncDecision.PULL_REMOTE,
                    reason = "Fast-forward pull (only remote changed since revision $baseRevision)"
                )
                localEdited && remoteEdited -> resolveDivergence(local, remote)
                else -> {
                    // Neither side exceeded baseRevision, yet content differs (e.g. clock/reset anomaly)
                    when {
                        remote.revision > local.revision -> StcSyncResolution(
                            decision = StcSyncDecision.PULL_REMOTE,
                            reason = "Remote has newer revision"
                        )
                        local.revision > remote.revision -> StcSyncResolution(
                            decision = StcSyncDecision.PUSH_LOCAL,
                            reason = "Local has newer revision"
                        )
                        else -> resolveDivergence(local, remote)
                    }
                }
            }
        }

        // 4. Legacy v0 fallback (both local and remote have revision == 0 and baseRevision == 0)
        val localDirty = lastSyncedAt > 0L && local.lastModified > lastSyncedAt
        val remoteDirty = lastSyncedAt > 0L && remote.lastModified > lastSyncedAt

        return when {
            localDirty && !remoteDirty -> StcSyncResolution(
                decision = StcSyncDecision.PUSH_LOCAL,
                reason = "Legacy fast-forward push"
            )
            !localDirty && remoteDirty -> StcSyncResolution(
                decision = StcSyncDecision.PULL_REMOTE,
                reason = "Legacy fast-forward pull"
            )
            localDirty && remoteDirty -> resolveDivergence(local, remote)
            lastSyncedAt == 0L && local.hasProgress && remote.hasProgress -> resolveDivergence(local, remote)
            !local.hasProgress && local.explicitlyResetAt == null && remote.hasProgress -> StcSyncResolution(
                decision = StcSyncDecision.PULL_REMOTE,
                reason = "Local untouched; pulling remote progress"
            )
            !remote.hasProgress && remote.explicitlyResetAt == null && local.hasProgress -> StcSyncResolution(
                decision = StcSyncDecision.PUSH_LOCAL,
                reason = "Remote untouched; pushing local progress"
            )
            local.lastModified > remote.lastModified -> StcSyncResolution(
                decision = StcSyncDecision.PUSH_LOCAL,
                reason = "Legacy timestamp push"
            )
            remote.lastModified > local.lastModified -> StcSyncResolution(
                decision = StcSyncDecision.PULL_REMOTE,
                reason = "Legacy timestamp pull"
            )
            else -> StcSyncResolution(
                decision = StcSyncDecision.NO_OP,
                reason = "Legacy timestamps equal"
            )
        }
    }

    private fun resolveDivergence(
        local: StcVersionedMeta,
        remote: StcVersionedMeta
    ): StcSyncResolution {
        // Auto-resolve when one side is completely untouched (and not explicitly reset)
        if (!local.hasProgress && local.explicitlyResetAt == null && remote.hasProgress) {
            return StcSyncResolution(
                decision = StcSyncDecision.PULL_REMOTE,
                reason = "Local has no progress; pulling remote copy"
            )
        }
        if (!remote.hasProgress && remote.explicitlyResetAt == null && local.hasProgress) {
            return StcSyncResolution(
                decision = StcSyncDecision.PUSH_LOCAL,
                reason = "Remote has no progress; pushing local copy"
            )
        }
        return StcSyncResolution(
            decision = StcSyncDecision.CONFLICT,
            reason = "Both devices have diverging progress"
        )
    }
}
