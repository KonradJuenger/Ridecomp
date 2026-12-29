package com.ridecomp.core.source

import com.ridecomp.core.engine.route.GpxPoint
import com.ridecomp.core.util.Outcome

public enum class KomootError { SIGN_IN, SESSION, INVALID_LINK, UNAVAILABLE, NETWORK, INVALID_DATA, TOO_LARGE, SAVE }

public data class KomootTour(val id: Long, val name: String, val distanceM: Double?, val isPlanned: Boolean)

public data class KomootPage(val tours: List<KomootTour>, val previous: String?, val next: String?)

public data class KomootTrack(val name: String, val points: List<GpxPoint>)

public interface KomootSource {
    public suspend fun restore(): KomootAccount?

    public suspend fun signOut(): Outcome<Unit, KomootError>

    public suspend fun signIn(email: String, password: String): Outcome<KomootAccount, KomootError>

    public suspend fun sharedTour(link: String): Outcome<KomootTrack, KomootError>
}

/** Opaque session. The presentation layer never receives a token. */
public interface KomootAccount {
    public suspend fun tours(cursor: String? = null): Outcome<KomootPage, KomootError>

    public suspend fun download(id: Long): Outcome<KomootTrack, KomootError>
}
