package com.travellog.app

import android.app.Application
import com.travellog.core.data.dataModule
import com.travellog.core.network.NetworkConfig
import com.travellog.core.network.networkModule
import com.travellog.feature.addrecord.addRecordFeatureModule
import com.travellog.feature.map.mapFeatureModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class TravelLogApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@TravelLogApplication)
            modules(
                networkModule(
                    NetworkConfig(
                        baseUrl = BuildConfig.API_BASE_URL,
                        kakaoRestApiKey = BuildConfig.KAKAO_REST_API_KEY,
                        enableLogging = BuildConfig.DEBUG,
                    ),
                ),
                dataModule,
                mapFeatureModule,
                addRecordFeatureModule,
            )
        }
    }
}
