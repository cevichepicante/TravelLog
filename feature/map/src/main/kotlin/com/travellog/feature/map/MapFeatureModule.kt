package com.travellog.feature.map

import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val mapFeatureModule = module {
    viewModel { GlobeViewModel(androidContext(), get()) }
}
