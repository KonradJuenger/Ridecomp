package com.ridecomp.core.repository

/** Whether the rider still has to be told that the database was found damaged (T10.22). Implemented in :data. */
public interface DamageNoticeRepository {
    public suspend fun isPending(): Boolean

    public suspend fun dismiss()
}
