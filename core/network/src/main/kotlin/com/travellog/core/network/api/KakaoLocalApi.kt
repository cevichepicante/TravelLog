package com.travellog.core.network.api

import com.travellog.core.network.dto.kakao.KakaoLocalSearchResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface KakaoLocalApi {

    @GET("v2/local/search/keyword.json")
    suspend fun searchKeyword(
        @Query("query") query: String,
        @Query("x") x: Double? = null,
        @Query("y") y: Double? = null,
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 15,
    ): KakaoLocalSearchResponse
}
