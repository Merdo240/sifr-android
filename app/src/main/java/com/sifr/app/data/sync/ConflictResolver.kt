package com.sifr.app.data.sync

import com.sifr.app.domain.models.RecordItem
import com.sifr.app.domain.models.SyncStatus

/**
 * Deterministic, clock-skew resilient, idempotent conflict resolver for two-device sync.
 *
 * Documented Conflict Resolution Rules (applied identically on both devices):
 * 1. New UUID (no local record): insert remote record marked SYNCED.
 * 2. Identical content (motherName, personName, note, deletedAt): idempotent no-op,
 *    preserving the higher revision/timestamp and marking SYNCED.
 * 3. Causal revision comparison (Lamport-style logical clock): strictly higher `revision`
 *    always wins, making normal edits resilient to skewed device wall clocks.
 * 4. Equal-revision concurrent conflict:
 *    a. Tombstone wins over live edit (`deletedAt != null` wins) so deleted records are
 *       never silently resurrected.
 *    b. If deletion state matches, higher `updatedAt` wins.
 *    c. If `updatedAt` is also tied, lexicographically greater `deviceId` wins so both
 *       devices always converge to the exact same record state.
 */
object ConflictResolver {

    enum class ResolutionAction {
        INSERT,
        UPDATE_FROM_REMOTE,
        KEEP_LOCAL,
        NO_OP_IDENTICAL,
        CONFLICT_RESOLVED
    }

    data class ResolutionResult(
        val winner: RecordItem,
        val action: ResolutionAction,
        val hadConflict: Boolean
    )

    fun resolve(local: RecordItem?, incoming: RecordItem): ResolutionResult {
        if (local == null) {
            return ResolutionResult(
                winner = incoming.copy(syncStatus = SyncStatus.SYNCED),
                action = ResolutionAction.INSERT,
                hadConflict = false
            )
        }

        require(local.id == incoming.id) { "ConflictResolver requires matching UUIDs" }

        if (hasSameContent(local, incoming)) {
            val bestRevision = maxOf(local.revision, incoming.revision)
            val bestUpdatedAt = maxOf(local.updatedAt, incoming.updatedAt)
            return ResolutionResult(
                winner = local.copy(
                    revision = bestRevision,
                    updatedAt = bestUpdatedAt,
                    syncStatus = SyncStatus.SYNCED
                ),
                action = ResolutionAction.NO_OP_IDENTICAL,
                hadConflict = false
            )
        }

        // Rule 3: Causal revision strictly dominates
        if (incoming.revision != local.revision) {
            return if (incoming.revision > local.revision) {
                ResolutionResult(
                    winner = incoming.copy(syncStatus = SyncStatus.SYNCED),
                    action = ResolutionAction.UPDATE_FROM_REMOTE,
                    hadConflict = false
                )
            } else {
                ResolutionResult(
                    winner = local.copy(syncStatus = SyncStatus.PENDING_UPLOAD),
                    action = ResolutionAction.KEEP_LOCAL,
                    hadConflict = false
                )
            }
        }

        // Rule 4: True concurrent conflict at identical revision
        // 4a: Tombstone wins over live edit
        if (incoming.isDeleted != local.isDeleted) {
            val winner = if (incoming.isDeleted) incoming else local
            return ResolutionResult(
                winner = winner.copy(syncStatus = SyncStatus.CONFLICT_RESOLVED),
                action = ResolutionAction.CONFLICT_RESOLVED,
                hadConflict = true
            )
        }

        // 4b: Wall-clock timestamp comparison
        if (incoming.updatedAt != local.updatedAt) {
            val winner = if (incoming.updatedAt > local.updatedAt) incoming else local
            return ResolutionResult(
                winner = winner.copy(syncStatus = SyncStatus.CONFLICT_RESOLVED),
                action = ResolutionAction.CONFLICT_RESOLVED,
                hadConflict = true
            )
        }

        // 4c: Deterministic tie-breaker by deviceId
        val winner = if (incoming.deviceId > local.deviceId) incoming else local
        return ResolutionResult(
            winner = winner.copy(syncStatus = SyncStatus.CONFLICT_RESOLVED),
            action = ResolutionAction.CONFLICT_RESOLVED,
            hadConflict = true
        )
    }

    /**
     * Determines whether `local` should be sent to a peer whose manifest entry
     * reports `remoteRevision`, `remoteUpdatedAt`, and `remoteIsDeleted`.
     */
    fun shouldSendToPeer(
        local: RecordItem,
        remoteRevision: Long?,
        remoteUpdatedAt: Long?,
        remoteIsDeleted: Boolean?
    ): Boolean {
        if (remoteRevision == null || remoteUpdatedAt == null || remoteIsDeleted == null) {
            return true
        }
        return when {
            local.revision > remoteRevision -> true
            local.revision < remoteRevision -> false
            local.isDeleted != remoteIsDeleted -> local.isDeleted
            local.updatedAt != remoteUpdatedAt -> local.updatedAt > remoteUpdatedAt
            else -> false
        }
    }

    fun hasSameContent(a: RecordItem, b: RecordItem): Boolean {
        return a.motherName == b.motherName &&
            a.personName == b.personName &&
            a.note == b.note &&
            (a.deletedAt != null) == (b.deletedAt != null)
    }
}
