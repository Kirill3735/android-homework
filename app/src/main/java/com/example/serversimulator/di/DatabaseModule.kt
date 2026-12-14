package com.example.serversimulator.di

import android.content.Context
import com.example.serversimulator.data.db.ServerDao
import com.example.serversimulator.data.db.ServerDatabase
import com.example.serversimulator.data.db.buildServerDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): ServerDatabase =
        buildServerDatabase(context)

    @Provides
    @Singleton
    fun serverDao(database: ServerDatabase): ServerDao = database.serverDao()
}
