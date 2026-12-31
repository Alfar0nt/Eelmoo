package id.eelmoo.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import id.eelmoo.app.data.dao.AnnouncementDao
import id.eelmoo.app.data.dao.AppMetaDao
import id.eelmoo.app.data.dao.CourseDao
import id.eelmoo.app.data.dao.DeadlineDao
import id.eelmoo.app.data.dao.Ilmu2CourseDao
import id.eelmoo.app.data.dao.ProfileDao
import id.eelmoo.app.data.dao.RoadmapDao
import id.eelmoo.app.data.dao.ScheduleSlotDao
import id.eelmoo.app.data.dao.SemesterDao
import id.eelmoo.app.data.dao.SiamikAcademicDao
import id.eelmoo.app.data.entity.AnnouncementEntity
import id.eelmoo.app.data.entity.AppMetaEntity
import id.eelmoo.app.data.entity.CourseEntity
import id.eelmoo.app.data.entity.DeadlineEntity
import id.eelmoo.app.data.entity.Ilmu2CourseEntity
import id.eelmoo.app.data.entity.ProfileEntity
import id.eelmoo.app.data.entity.RoadmapMilestoneEntity
import id.eelmoo.app.data.entity.RoadmapProdiEntity
import id.eelmoo.app.data.entity.ScheduleSlotEntity
import id.eelmoo.app.data.entity.SemesterEntity
import id.eelmoo.app.data.entity.SiamikPresensiEntity
import id.eelmoo.app.data.entity.SiamikTranscriptEntity

@Database(
    entities = [
        ProfileEntity::class,
        SemesterEntity::class,
        CourseEntity::class,
        ScheduleSlotEntity::class,
        DeadlineEntity::class,
        AnnouncementEntity::class,
        RoadmapProdiEntity::class,
        RoadmapMilestoneEntity::class,
        AppMetaEntity::class,
        Ilmu2CourseEntity::class,
        SiamikTranscriptEntity::class,
        SiamikPresensiEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun semesterDao(): SemesterDao
    abstract fun courseDao(): CourseDao
    abstract fun scheduleSlotDao(): ScheduleSlotDao
    abstract fun deadlineDao(): DeadlineDao
    abstract fun announcementDao(): AnnouncementDao
    abstract fun roadmapDao(): RoadmapDao
    abstract fun appMetaDao(): AppMetaDao
    abstract fun ilmu2CourseDao(): Ilmu2CourseDao
    abstract fun siamikAcademicDao(): SiamikAcademicDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "eelmoo.db")
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
