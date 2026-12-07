package com.example.serversimulator.di

import com.example.serversimulator.data.RoomServerRepository
import com.example.serversimulator.data.ServerRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun serverRepository(impl: RoomServerRepository): ServerRepository
}
