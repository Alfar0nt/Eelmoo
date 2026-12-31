package id.eelmoo.app.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `siamik_transcript` (
                `key` TEXT NOT NULL,
                `semester` TEXT NOT NULL,
                `code` TEXT,
                `courseName` TEXT NOT NULL,
                `sks` REAL,
                `grade` TEXT,
                `credit` REAL,
                `weighted` REAL,
                `note` TEXT,
                `syncedAt` INTEGER NOT NULL,
                PRIMARY KEY(`key`)
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_siamik_transcript_semester` ON `siamik_transcript` (`semester`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_siamik_transcript_code` ON `siamik_transcript` (`code`)")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `siamik_presensi` (
                `key` TEXT NOT NULL,
                `code` TEXT,
                `courseName` TEXT NOT NULL,
                `sks` REAL,
                `className` TEXT,
                `attendanceText` TEXT,
                `attendancePercent` REAL,
                `syncedAt` INTEGER NOT NULL,
                PRIMARY KEY(`key`)
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_siamik_presensi_code` ON `siamik_presensi` (`code`)")
    }
}