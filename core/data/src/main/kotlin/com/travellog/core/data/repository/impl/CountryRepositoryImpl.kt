package com.travellog.core.data.repository.impl

import android.content.Context
import android.util.JsonReader
import com.travellog.core.model.CountryOption
import com.travellog.core.model.repository.CountryRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStreamReader
import javax.inject.Inject
import javax.inject.Singleton

// countries.geojson은 :feature:map이 지구본 렌더링에 쓰는 것과 동일한 자산이다(빌드 시 앱 전체 assets로 병합됨).
// 지구본과 국가 선택 UI가 항상 같은 코드/이름 목록을 참조하도록 이 파일을 단일 출처로 삼는다.
@Singleton
class CountryRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : CountryRepository {

    private var cache: List<CountryOption>? = null

    override suspend fun searchCountries(query: String): List<CountryOption> {
        if (query.isBlank()) return emptyList()
        val countries = loadCountries()
        return countries.filter { it.name.contains(query, ignoreCase = true) }
    }

    // 파일이 14MB 이상이라 readText()로 전체를 문자열로 올리면 OOM이 난다.
    // JsonReader로 스트리밍 파싱하면서, 검색에 필요 없는 geometry(좌표 배열 — 용량 대부분 차지)는 skipValue()로 건너뛴다.
    private suspend fun loadCountries(): List<CountryOption> {
        cache?.let { return it }
        return withContext(Dispatchers.IO) {
            val countries = buildList {
                context.assets.open("countries.geojson").use { input ->
                    JsonReader(InputStreamReader(input, Charsets.UTF_8)).use { reader ->
                        reader.beginObject()
                        while (reader.hasNext()) {
                            if (reader.nextName() == "features") {
                                reader.beginArray()
                                while (reader.hasNext()) {
                                    parseFeature(reader)?.let { add(it) }
                                }
                                reader.endArray()
                            } else {
                                reader.skipValue()
                            }
                        }
                        reader.endObject()
                    }
                }
            }.sortedBy { it.name }
            cache = countries
            countries
        }
    }

    private fun parseFeature(reader: JsonReader): CountryOption? {
        var name: String? = null
        var code: String? = null
        reader.beginObject()
        while (reader.hasNext()) {
            if (reader.nextName() == "properties") {
                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "name" -> name = reader.nextString()
                        "ISO3166-1-Alpha-3" -> code = reader.nextString()
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()
            } else {
                reader.skipValue() // geometry 등
            }
        }
        reader.endObject()

        val resolvedName = name?.takeIf { it.isNotEmpty() } ?: return null
        val resolvedCode = code?.takeIf { it.isNotEmpty() && it != "-99" } ?: resolvedName
        return CountryOption(resolvedCode, resolvedName)
    }
}
