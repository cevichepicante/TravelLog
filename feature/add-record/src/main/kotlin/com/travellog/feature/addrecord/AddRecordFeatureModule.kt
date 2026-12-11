package com.travellog.feature.addrecord

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val addRecordFeatureModule = module {
    viewModelOf(::TripUploadViewModel)
}
