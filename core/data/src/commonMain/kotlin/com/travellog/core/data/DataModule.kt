package com.travellog.core.data

import com.travellog.core.model.repository.AuthRepository
import com.travellog.core.model.repository.BadgeRepository
import com.travellog.core.model.repository.MapRepository
import com.travellog.core.model.repository.PhotoRepository
import com.travellog.core.model.repository.PlaceRepository
import com.travellog.core.model.repository.ScheduleRepository
import com.travellog.core.model.repository.TripRepository
import com.travellog.core.model.repository.UserRepository
import com.travellog.core.network.TokenStore
import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module

/** 플랫폼별 의존성: DataStore<Preferences>, CountryRepository */
internal expect val platformDataModule: Module

val dataModule: Module = module {
    includes(platformDataModule)

    single { DataStoreTokenStore(get()) } bind TokenStore::class

    single<AuthRepository> { AuthRepositoryImpl(get(), get()) }
    single<UserRepository> { UserRepositoryImpl(get()) }
    single<TripRepository> { TripRepositoryImpl(get()) }
    single<PhotoRepository> { PhotoRepositoryImpl(get()) }
    single<PlaceRepository> { PlaceRepositoryImpl(get(), get()) }
    single<MapRepository> { MapRepositoryImpl(get()) }
    single<BadgeRepository> { BadgeRepositoryImpl(get()) }
    single<ScheduleRepository> { ScheduleRepositoryImpl(get()) }
}
