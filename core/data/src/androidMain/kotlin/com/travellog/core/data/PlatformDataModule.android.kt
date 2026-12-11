package com.travellog.core.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.travellog.core.model.repository.CountryRepository
import okio.Path.Companion.toPath
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module
import java.io.File

internal actual val platformDataModule: Module = module {
    single {
        // 기존 Android 전용 DataStore와 같은 파일 위치 (files/datastore/)
        PreferenceDataStoreFactory.createWithPath(
            produceFile = { File(androidContext().filesDir, "datastore/$PREFS_FILE_NAME").absolutePath.toPath() },
        )
    }
    single<CountryRepository> { CountryRepositoryImpl(androidContext()) }
}
