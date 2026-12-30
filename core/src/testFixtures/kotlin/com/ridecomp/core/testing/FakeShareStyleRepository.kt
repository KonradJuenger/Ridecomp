package com.ridecomp.core.testing

import com.ridecomp.core.engine.share.SavedShareStyle
import com.ridecomp.core.repository.ShareStyleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** In-memory [ShareStyleRepository]. */
public class FakeShareStyleRepository : ShareStyleRepository {
    private val styles = MutableStateFlow<List<SavedShareStyle>>(emptyList())

    override fun observe(): MutableStateFlow<List<SavedShareStyle>> = styles

    override suspend fun save(style: SavedShareStyle) {
        styles.update { all -> all.filter { it.name != style.name } + style }
    }

    override suspend fun delete(name: String) {
        styles.update { all -> all.filter { it.name != name } }
    }
}
