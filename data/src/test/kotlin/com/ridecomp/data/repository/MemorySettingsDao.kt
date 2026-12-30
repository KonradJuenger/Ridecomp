package com.ridecomp.data.repository

import com.ridecomp.data.db.dao.SettingsDao
import com.ridecomp.data.db.entity.SettingEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** In-memory [SettingsDao]; [written] holds the keys stored since it was last cleared. */
internal class MemorySettingsDao : SettingsDao {
    private val rows = MutableStateFlow(emptyMap<String, String>())
    val written = mutableSetOf<String>()

    override fun observe(key: String): Flow<String?> = rows.map { it[key] }

    override suspend fun get(key: String): String? = rows.value[key]

    override fun observeAll(): Flow<List<SettingEntity>> = rows.map { all ->
        all.map { SettingEntity(it.key, it.value) }
    }

    override suspend fun getAll(): List<SettingEntity> = observeAll().first()

    override suspend fun upsert(setting: SettingEntity) = upsertAll(listOf(setting))

    override suspend fun upsertAll(settings: List<SettingEntity>) {
        written += settings.map { it.key }
        rows.update { it + settings.associate { row -> row.key to row.value } }
    }

    override suspend fun upsertIfOn(key: String, value: String, flagKey: String) {
        if (rows.value[flagKey] == true.toString()) upsert(SettingEntity(key, value))
    }

    override suspend fun delete(key: String) = rows.update { it - key }
}
