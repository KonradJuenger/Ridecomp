package com.ridecomp.data.repository

import com.ridecomp.core.engine.share.SavedShareStyle
import com.ridecomp.core.repository.ShareStyleRepository
import com.ridecomp.data.db.dao.SettingsDao
import com.ridecomp.data.db.entity.SettingEntity
import com.ridecomp.data.json.ShareStylesJson
import com.ridecomp.data.mapper.SettingsKeys
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** "Gayaku" in the `settings` table as one JSON value (T34.3, no migration). */
class ShareStyleRepositoryImpl(private val dao: SettingsDao) : ShareStyleRepository {
    override fun observe(): Flow<List<SavedShareStyle>> =
        dao.observe(SettingsKeys.SHARE_STYLES).map(ShareStylesJson::decode).distinctUntilChanged()

    override suspend fun save(style: SavedShareStyle) = change { all ->
        val index = all.indexOfFirst { it.name == style.name }
        if (index >= 0) all.toMutableList().also { it[index] = style } else all + style
    }

    override suspend fun delete(name: String) = change { all -> all.filter { it.name != name } }

    private suspend fun change(edit: (List<SavedShareStyle>) -> List<SavedShareStyle>) {
        val next = edit(ShareStylesJson.decode(dao.get(SettingsKeys.SHARE_STYLES))).takeLast(SavedShareStyle.MAX_SAVED)
        dao.upsert(SettingEntity(SettingsKeys.SHARE_STYLES, ShareStylesJson.encode(next)))
    }
}
