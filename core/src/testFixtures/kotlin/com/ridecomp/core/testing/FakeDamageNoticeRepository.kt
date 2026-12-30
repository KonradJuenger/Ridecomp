package com.ridecomp.core.testing

import com.ridecomp.core.repository.DamageNoticeRepository

public class FakeDamageNoticeRepository(public var isPending: Boolean = false) : DamageNoticeRepository {
    override suspend fun isPending(): Boolean = isPending

    override suspend fun dismiss() {
        isPending = false
    }
}
