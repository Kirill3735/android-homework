package com.example.serversimulator

import android.app.Application
import android.content.pm.ApplicationInfo
import android.util.Log
import com.example.serversimulator.data.ServerRepository
import com.example.serversimulator.data.network.NetworkConfig
import com.example.serversimulator.data.network.WeatherApi
import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

private const val HTTP_LOG_TAG = "ServerHttp"

class ServerApp : Application() {

    private val json = Json { ignoreUnknownKeys = true }

    private val isDebuggable: Boolean
        get() = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    private val client by lazy {
        OkHttpClient.Builder()
            .callTimeout(NetworkConfig.CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .apply {
                // Лог запросов только в отладочной сборке
                if (isDebuggable) {
                    addInterceptor(
                        HttpLoggingInterceptor { Log.d(HTTP_LOG_TAG, it) }.apply {
                            level = HttpLoggingInterceptor.Level.BASIC
                        }
                    )
                }
            }
            .build()
    }

    private val api by lazy {
        Retrofit.Builder()
            .baseUrl(NetworkConfig.BASE_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(WeatherApi::class.java)
    }

    // Один репозиторий на всё приложение, создаётся при первом обращении
    val repository by lazy { ServerRepository(api) }
}
