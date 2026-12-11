package com.travellog.core.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.travellog.core.model.CountryOption
import com.travellog.core.model.repository.CountryRepository
import kotlinx.cinterop.ExperimentalForeignApi
import okio.Path.Companion.toPath
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
internal actual val platformDataModule: Module = module {
    single {
        PreferenceDataStoreFactory.createWithPath(
            produceFile = {
                val documents: NSURL? = NSFileManager.defaultManager.URLForDirectory(
                    directory = NSDocumentDirectory,
                    inDomain = NSUserDomainMask,
                    appropriateForURL = null,
                    create = false,
                    error = null,
                )
                "${requireNotNull(documents).path}/$PREFS_FILE_NAME".toPath()
            },
        )
    }
    single<CountryRepository> { IosCountryRepository() }
}

// TODO(iOS 단계): 앱 번들의 countries.geojson을 읽어 검색하도록 구현
private class IosCountryRepository : CountryRepository {
    override suspend fun searchCountries(query: String): List<CountryOption> = emptyList()
}
