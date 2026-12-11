package com.travellog.feature.map

import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** 플랫폼별 의존성: CountryGeoJsonLoader */
internal expect val mapPlatformModule: Module

val mapFeatureModule = module {
    includes(mapPlatformModule)
    viewModelOf(::GlobeViewModel)
}
