package com.vipuljha.brim.data.datastore

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import com.vipuljha.brim.domain.SettingsRepository
import com.vipuljha.brim.model.UserSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import javax.inject.Inject

internal val settingsJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

object SettingsSerializer : Serializer<UserSettings> {
    override val defaultValue: UserSettings = UserSettings()

    override suspend fun readFrom(input: InputStream): UserSettings = try {
        settingsJson.decodeFromString<SettingsDocument>(input.readBytes().decodeToString()).toSettings()
    } catch (e: SerializationException) {
        throw CorruptionException("Unreadable settings file", e)
    } catch (e: IllegalArgumentException) {
        throw CorruptionException("Unreadable settings file", e)
    }

    override suspend fun writeTo(t: UserSettings, output: OutputStream) {
        output.write(settingsJson.encodeToString(SettingsDocument.from(t)).encodeToByteArray())
    }
}

/** A corrupt settings file is replaced with the defaults rather than crashing the app. */
fun createSettingsDataStore(scope: CoroutineScope, produceFile: () -> File): DataStore<UserSettings> =
    DataStoreFactory.create(
        serializer = SettingsSerializer,
        corruptionHandler = ReplaceFileCorruptionHandler { UserSettings() },
        scope = scope,
        produceFile = produceFile
    )

class DataStoreSettingsRepository @Inject constructor(private val dataStore: DataStore<UserSettings>) :
    SettingsRepository {
    override val settings: Flow<UserSettings> = dataStore.data

    override suspend fun update(transform: (UserSettings) -> UserSettings): UserSettings =
        dataStore.updateData { transform(it) }
}
