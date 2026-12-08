package dev.cliffdetech.depthveil.core.data

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object InfrastructureModule {
    @Provides @Singleton
    fun database(@ApplicationContext context: Context): DepthveilDatabase =
        Room.databaseBuilder(context, DepthveilDatabase::class.java, "depthveil.db").build()
}
