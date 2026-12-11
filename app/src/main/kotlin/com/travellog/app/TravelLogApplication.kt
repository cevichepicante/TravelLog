package com.travellog.app

import android.app.Application
import com.travellog.core.network.NetworkConfig
import com.travellog.shared.appModules
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class TravelLogApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@TravelLogApplication)
            modules(
                appModules(
                    NetworkConfig(
                        baseUrl = BuildConfig.API_BASE_URL,
                        kakaoRestApiKey = BuildConfig.KAKAO_REST_API_KEY,
                        enableLogging = BuildConfig.DEBUG,
                    ),
                ),
            )
        }
    }
}
