package com.travellog.core.network.di

import javax.inject.Qualifier

// 백엔드용 Retrofit/OkHttpClient와 구분하기 위한 카카오 로컬 API 전용 바인딩 식별자.
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class KakaoApi
