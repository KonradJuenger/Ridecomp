package com.ridecomp.core.testing

import com.ridecomp.core.engine.route.GpxPoint
import com.ridecomp.core.source.KomootAccount
import com.ridecomp.core.source.KomootError
import com.ridecomp.core.source.KomootPage
import com.ridecomp.core.source.KomootSource
import com.ridecomp.core.source.KomootTour
import com.ridecomp.core.source.KomootTrack
import com.ridecomp.core.util.Outcome
import com.ridecomp.core.util.asSuccess

public class FakeKomootSource :
    KomootSource,
    KomootAccount {
    public var track: Outcome<KomootTrack, KomootError> = KomootTrack(
        "Lake",
        listOf(GpxPoint(0.0, 0.0, 20.0), GpxPoint(0.01, 0.0, 50.0)),
    ).asSuccess()

    private var saved: KomootAccount? = null

    override suspend fun restore(): KomootAccount? = saved

    override suspend fun signOut(): Outcome<Unit, KomootError> {
        saved = null
        return Unit.asSuccess()
    }

    override suspend fun signIn(email: String, password: String): Outcome<KomootAccount, KomootError> {
        saved = this
        return this.asSuccess()
    }

    override suspend fun tours(cursor: String?): Outcome<KomootPage, KomootError> = when (cursor) {
        "second" -> KomootPage(listOf(KomootTour(2, "Lake", null, false)), "first", null)
        else -> KomootPage(listOf(KomootTour(1, "Hill", 200.0, true)), null, "second")
    }.asSuccess()

    override suspend fun download(id: Long): Outcome<KomootTrack, KomootError> = track

    override suspend fun sharedTour(link: String): Outcome<KomootTrack, KomootError> = track
}
