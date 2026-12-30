package id.eelmoo.app.data.remote

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import id.eelmoo.app.data.AppDatabase
import id.eelmoo.app.data.entity.RoadmapMilestoneEntity
import id.eelmoo.app.data.entity.RoadmapProdiEntity
import id.eelmoo.app.data.repository.RoadmapProdiMatcher
import id.eelmoo.app.data.repository.RoadmapRepositoryImpl
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoadmapProdiMatcherTest {
    @Test
    fun normalizesKnownProdiNames() {
        assertEquals("sistem-informasi", RoadmapProdiMatcher.normalize("Sistem Informasi"))
        assertEquals("sistem-informasi", RoadmapProdiMatcher.normalize(" sistem informasi "))
        assertEquals("informatika", RoadmapProdiMatcher.normalize("Informatika"))
    }

    @Test
    fun repositoryResolvesKnownProdiAndReturnsEmptyForUnknown() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()
        try {
            db.roadmapDao().upsertProdi(RoadmapProdiEntity("sistem-informasi", "Sistem Informasi", 1))
            db.roadmapDao().upsertMilestones(
                listOf(RoadmapMilestoneEntity("sistem-informasi:0", "sistem-informasi", "PKL", "6-7", "s", 0)),
            )
            val repo = RoadmapRepositoryImpl(db)
            assertEquals(1, repo.observeMilestones("Sistem Informasi").first().size)
            assertEquals(1, repo.observeMilestones(" sistem informasi ").first().size)
            assertTrue(repo.observeMilestones("prodi-tidak-ada").first().isEmpty())
        } finally {
            db.close()
        }
    }
}
