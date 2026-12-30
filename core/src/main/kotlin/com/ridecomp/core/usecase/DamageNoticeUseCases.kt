package com.ridecomp.core.usecase

import com.ridecomp.core.repository.DamageNoticeRepository

/** "Sebagian data ride rusak" in History (T10.22): from the moment damage is found until the rider closes it. */
public class HasDamageNoticeUseCase(private val repository: DamageNoticeRepository) {
    public suspend operator fun invoke(): Boolean = repository.isPending()
}

public class DismissDamageNoticeUseCase(private val repository: DamageNoticeRepository) {
    public suspend operator fun invoke(): Unit = repository.dismiss()
}
