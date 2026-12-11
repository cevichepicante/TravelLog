package com.travellog.core.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpResponseValidator
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/** 서버가 보낸 오류 (`{ error: { code, message } }`). */
class ApiException(
    val status: Int,
    val code: String,
    override val message: String,
) : Exception("[$status $code] $message")

data class AuthTokens(val accessToken: String, val refreshToken: String)

/** 토큰 저장소. 구현은 core:data (DataStore). */
interface TokenStore {
    suspend fun get(): AuthTokens?
    suspend fun save(tokens: AuthTokens)
    suspend fun clear()
}

val TravelLogJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = true
    encodeDefaults = true
}

/**
 * TravelLog API용 HttpClient.
 * - 인증: Bearer 토큰을 붙이고, 401이면 refresh 토큰으로 갱신 후 재시도
 * - 오류: 2xx가 아니면 [ApiException]
 * 엔진은 플랫폼 의존성(Android OkHttp, iOS Darwin)에서 자동 선택된다.
 */
fun createTravelLogHttpClient(
    baseUrl: String,
    tokenStore: TokenStore,
    enableLogging: Boolean,
): HttpClient = HttpClient {
    expectSuccess = false

    install(ContentNegotiation) { json(TravelLogJson) }
    install(HttpTimeout) {
        connectTimeoutMillis = 30_000
        requestTimeoutMillis = 60_000
    }
    if (enableLogging) {
        install(Logging) { level = LogLevel.INFO }
    }

    defaultRequest {
        url(baseUrl)
        header("Accept-Language", "ko")
        contentType(ContentType.Application.Json)
    }

    install(Auth) {
        bearer {
            loadTokens { tokenStore.get()?.let { BearerTokens(it.accessToken, it.refreshToken) } }
            refreshTokens {
                val refresh = oldTokens?.refreshToken ?: return@refreshTokens null
                val response = client.post("auth/token/refresh") {
                    markAsRefreshTokenRequest()
                    setBody(RefreshRequest(refresh))
                }
                if (!response.status.isSuccess()) {
                    tokenStore.clear()
                    return@refreshTokens null
                }
                val tokens = response.body<DataDto<TokensDto>>().data
                tokenStore.save(AuthTokens(tokens.accessToken, tokens.refreshToken))
                BearerTokens(tokens.accessToken, tokens.refreshToken)
            }
            // 로그인·가입·갱신 요청에는 토큰을 붙이지 않는다 (로그아웃은 토큰 필요)
            sendWithoutRequest { request ->
                val segments = request.url.encodedPathSegments
                "auth" !in segments || segments.lastOrNull() == "sign-out"
            }
        }
    }

    HttpResponseValidator {
        validateResponse { response ->
            if (response.status.isSuccess()) return@validateResponse
            val text = response.bodyAsText()
            val error = runCatching { TravelLogJson.decodeFromString(ErrorBodyDto.serializer(), text).error }.getOrNull()
            throw ApiException(
                status = response.status.value,
                code = error?.code ?: "HTTP_${response.status.value}",
                message = error?.message ?: text.take(200),
            )
        }
    }
}
