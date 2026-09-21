package com.travellog.core.network.interceptor

import okhttp3.Interceptor
import okhttp3.Response

class KakaoAuthInterceptor(
    private val restApiKey: String,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request().newBuilder()
            .header("Authorization", "KakaoAK $restApiKey")
            .build()
        return chain.proceed(request)
    }
}
