package com.vipuljha.brim.data.datastore

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.model.ThemeMode
import com.vipuljha.brim.model.UserSettings
import com.vipuljha.brim.model.Volume
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class DataStoreSettingsRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val file: File get() = File(folder.root, "datastore/settings.json")

    private fun TestScope.openStore(): Pair<DataStoreSettingsRepository, Job> {
        val job = Job()
        val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler) + job)
        return DataStoreSettingsRepository(createSettingsDataStore(scope) { file }) to job
    }

    @Test
    fun withoutAFile_theDefaultsApply() = runTest {
        val (repository, job) = openStore()

        assertThat(repository.settings.first()).isEqualTo(UserSettings())
        job.cancelAndJoin()
    }

    @Test
    fun updatesAreEmitted_andSurviveARestart() = runTest {
        val (repository, job) = openStore()
        repository.settings.test {
            assertThat(awaitItem().glassSize).isEqualTo(Volume(250))
            val stored = repository.update { it.copy(glassSize = Volume(330), theme = ThemeMode.DARK) }
            assertThat(stored.glassSize).isEqualTo(Volume(330))
            assertThat(awaitItem().theme).isEqualTo(ThemeMode.DARK)
        }
        job.cancelAndJoin()

        assertThat(file.readText()).contains("\"glassSizeMl\":330")
        val (reopened, job2) = openStore()
        assertThat(reopened.settings.first().glassSize).isEqualTo(Volume(330))
        job2.cancelAndJoin()
    }

    @Test
    fun aCorruptFile_isReplacedWithDefaults() = runTest {
        file.parentFile!!.mkdirs()
        file.writeText("{ this is not json")
        val (repository, job) = openStore()

        assertThat(repository.settings.first()).isEqualTo(UserSettings())
        repository.update { it.copy(onboardingCompleted = true) }
        assertThat(repository.settings.first().onboardingCompleted).isTrue()
        job.cancelAndJoin()
    }
}
