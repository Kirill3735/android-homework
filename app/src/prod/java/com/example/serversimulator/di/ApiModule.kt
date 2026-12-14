package com.example.serversimulator.di

import com.example.serversimulator.data.network.MockNetworkMode
import com.example.serversimulator.data.network.NetworkModeController
import com.example.serversimulator.data.network.WeatherApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
object ApiModule {

    @Provides
    @Singleton
    fun weatherApi(retrofit: Retrofit): WeatherApi =
        retrofit.create(WeatherApi::class.java)

    @Provides
    @Singleton
    fun networkModeController(): NetworkModeController = object : NetworkModeController {
        override val isTestMode: Boolean = false
        override val currentMode: StateFlow<MockNetworkMode> =
            MutableStateFlow(MockNetworkMode.NORMAL)
        override fun setMode(mode: MockNetworkMode) = Unit
    }
}
