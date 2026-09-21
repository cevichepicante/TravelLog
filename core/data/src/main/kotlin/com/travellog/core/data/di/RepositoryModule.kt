package com.travellog.core.data.di

import com.travellog.core.data.repository.fake.FakeMapRepository
import com.travellog.core.data.repository.impl.AuthRepositoryImpl
import com.travellog.core.data.repository.impl.BadgeRepositoryImpl
import com.travellog.core.data.repository.impl.CountryRepositoryImpl
import com.travellog.core.data.repository.impl.FriendRepositoryImpl
import com.travellog.core.data.repository.impl.MemoRepositoryImpl
import com.travellog.core.data.repository.impl.PhotoRepositoryImpl
import com.travellog.core.data.repository.impl.PlaceRepositoryImpl
import com.travellog.core.data.repository.impl.ScheduleRepositoryImpl
import com.travellog.core.data.repository.impl.TripRepositoryImpl
import com.travellog.core.data.repository.impl.UserRepositoryImpl
import com.travellog.core.model.repository.AuthRepository
import com.travellog.core.model.repository.BadgeRepository
import com.travellog.core.model.repository.CountryRepository
import com.travellog.core.model.repository.FriendRepository
import com.travellog.core.model.repository.MapRepository
import com.travellog.core.model.repository.MemoRepository
import com.travellog.core.model.repository.PhotoRepository
import com.travellog.core.model.repository.PlaceRepository
import com.travellog.core.model.repository.ScheduleRepository
import com.travellog.core.model.repository.TripRepository
import com.travellog.core.model.repository.UserRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindBadgeRepository(impl: BadgeRepositoryImpl): BadgeRepository

    @Binds
    @Singleton
    abstract fun bindCountryRepository(impl: CountryRepositoryImpl): CountryRepository

    @Binds
    @Singleton
    abstract fun bindFriendRepository(impl: FriendRepositoryImpl): FriendRepository

    // TODO: 백엔드 API 확정되면 MapRepositoryImpl로 되돌리기
    @Binds
    @Singleton
    abstract fun bindMapRepository(impl: FakeMapRepository): MapRepository

    @Binds
    @Singleton
    abstract fun bindMemoRepository(impl: MemoRepositoryImpl): MemoRepository

    @Binds
    @Singleton
    abstract fun bindPhotoRepository(impl: PhotoRepositoryImpl): PhotoRepository

    @Binds
    @Singleton
    abstract fun bindPlaceRepository(impl: PlaceRepositoryImpl): PlaceRepository

    @Binds
    @Singleton
    abstract fun bindScheduleRepository(impl: ScheduleRepositoryImpl): ScheduleRepository

    @Binds
    @Singleton
    abstract fun bindTripRepository(impl: TripRepositoryImpl): TripRepository

    @Binds
    @Singleton
    abstract fun bindUserRepository(impl: UserRepositoryImpl): UserRepository
}
