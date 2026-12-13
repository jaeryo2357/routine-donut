package dev.routinedonut.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.routinedonut.data.local.*
import dev.routinedonut.data.repository.RoomPlanRepository
import dev.routinedonut.domain.repository.PlanRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object StorageModule {
    @Provides
    @Singleton
    fun repository(@ApplicationContext context: Context): PlanRepository {
        val db = Room.databaseBuilder(context, PlanDatabase::class.java, "plans.db").build()
        return RoomPlanRepository(db, LegacyPlans(context))
    }
}
