package com.rafiq.app.di

import android.content.Context
import androidx.room.Room
import com.rafiq.app.data.local.BookingRecordDao
import com.rafiq.app.data.local.ChatMessageDao
import com.rafiq.app.data.local.ContactDao
import com.rafiq.app.data.local.MedicationDao
import com.rafiq.app.data.local.PlaceDao
import com.rafiq.app.data.local.RafiqDatabase
import com.rafiq.app.data.repository.AssistantRepositoryImpl
import com.rafiq.app.data.repository.BookingRepositoryImpl
import com.rafiq.app.data.repository.PlaceRepositoryImpl
import com.rafiq.app.domain.repository.AssistantRepository
import com.rafiq.app.domain.repository.BookingRepository
import com.rafiq.app.domain.repository.PlaceRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppBindsModule {
    @Binds
    @Singleton
    abstract fun bindPlaceRepository(
        placeRepositoryImpl: PlaceRepositoryImpl
    ): PlaceRepository

    @Binds
    @Singleton
    abstract fun bindAssistantRepository(
        assistantRepositoryImpl: AssistantRepositoryImpl
    ): AssistantRepository

    @Binds
    @Singleton
    abstract fun bindBookingRepository(
        bookingRepositoryImpl: BookingRepositoryImpl
    ): BookingRepository
}

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideRafiqDatabase(@ApplicationContext context: Context): RafiqDatabase {
        return Room.databaseBuilder(
            context,
            RafiqDatabase::class.java,
            "rafiq_db"
        ).fallbackToDestructiveMigration()
         .build()
    }

    @Provides
    fun providePlaceDao(database: RafiqDatabase): PlaceDao {
        return database.placeDao()
    }

    @Provides
    fun provideContactDao(database: RafiqDatabase): ContactDao {
        return database.contactDao()
    }

    @Provides
    fun provideMedicationDao(database: RafiqDatabase): MedicationDao {
        return database.medicationDao()
    }

    @Provides
    fun provideChatMessageDao(database: RafiqDatabase): ChatMessageDao {
        return database.chatMessageDao()
    }

    @Provides
    fun provideBookingRecordDao(database: RafiqDatabase): BookingRecordDao {
        return database.bookingRecordDao()
    }
}
