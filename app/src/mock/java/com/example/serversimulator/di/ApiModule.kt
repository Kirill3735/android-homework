package com.example.serversimulator.di

import com.example.serversimulator.data.network.FakeWeatherApi
import com.example.serversimulator.data.network.MockNetworkModeController
import com.example.serversimulator.data.network.NetworkModeController
import com.example.serversimulator.data.network.WeatherApi
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class ApiModule {

    @Binds
    abstract fun weatherApi(impl: FakeWeatherApi): WeatherApi

    @Binds
    abstract fun networkModeController(impl: MockNetworkModeController): NetworkModeController
}
