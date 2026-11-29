package com.vipuljha.brim.model

sealed interface BackupImportResult {
    data class Restored(val intakeEntries: Int, val reminderEvents: Int, val goalChanges: Int) : BackupImportResult

    data class Rejected(val problem: BackupProblem) : BackupImportResult
}

enum class BackupProblem {
    /** Not JSON, or JSON from something other than Brim. */
    NOT_A_BRIM_BACKUP,

    /** Made by a newer version of Brim than this one. */
    NEWER_VERSION,

    /** A Brim backup whose contents are inconsistent or broken. */
    DAMAGED
}
