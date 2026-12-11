package com.travellog.shared

import com.travellog.core.data.dataModule
import com.travellog.core.network.NetworkConfig
import com.travellog.core.network.networkModule
import com.travellog.feature.addrecord.addRecordFeatureModule
import com.travellog.feature.map.mapFeatureModule
import org.koin.core.module.Module

/** 앱 전체 Koin 모듈. 플랫폼 진입점에서 startKoin { modules(appModules(config)) }로 사용한다. */
fun appModules(config: NetworkConfig): List<Module> = listOf(
    networkModule(config),
    dataModule,
    mapFeatureModule,
    addRecordFeatureModule,
)
