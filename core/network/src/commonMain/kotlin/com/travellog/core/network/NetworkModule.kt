package com.travellog.core.network

import org.koin.dsl.module

data class NetworkConfig(
    val baseUrl: String,
    val kakaoRestApiKey: String,
    val enableLogging: Boolean,
)

/** TokenStore는 core:data 모듈에서 제공한다. */
fun networkModule(config: NetworkConfig) = module {
    single { createTravelLogHttpClient(config.baseUrl, get(), config.enableLogging) }
    single { TravelLogApi(get()) }
    single { KakaoLocalApi(config.kakaoRestApiKey) }
}
