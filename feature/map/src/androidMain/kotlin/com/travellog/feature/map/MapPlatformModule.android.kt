package com.travellog.feature.map

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val mapPlatformModule: Module = module {
    single<CountryGeoJsonLoader> { AssetCountryGeoJsonLoader(androidContext()) }
}

/** app 모듈 assets의 countries.geojson을 읽는다. */
private class AssetCountryGeoJsonLoader(private val context: Context) : CountryGeoJsonLoader {
    override suspend fun load(): String = withContext(Dispatchers.IO) {
        context.assets.open("countries.geojson").bufferedReader().use { it.readText() }
    }
}
