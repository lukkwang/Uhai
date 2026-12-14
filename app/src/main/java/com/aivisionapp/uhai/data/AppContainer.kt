package com.aivisionapp.uhai.data

import com.aivisionapp.uhai.config.AppConfig
import com.aivisionapp.uhai.network.GeminiHttpService
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

interface AppContainer
{
    val geminiHttpRepository: GeminiHttpRepository
}


class DefaultAppContainer : AppContainer {
    private val baseUrl = "https://generativelanguage.googleapis.com/"

    private val json = Json {
        ignoreUnknownKeys = true
    }

//    val loggingInterceptor = HttpLoggingInterceptor().apply {
//        level = HttpLoggingInterceptor.Level.BODY
//    }

    val okHttpClient = OkHttpClient.Builder()
        //.addInterceptor(loggingInterceptor)
        .connectTimeout(AppConfig.CONNECTION_TIMEOUT, TimeUnit.SECONDS)
        .readTimeout(AppConfig.READ_TIMEOUT, TimeUnit.SECONDS)
        .writeTimeout(AppConfig.WRITE_TIMEOUT, TimeUnit.SECONDS)
        .build()

    private val retrofit: Retrofit = Retrofit.Builder()
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .baseUrl(baseUrl)
        .client(okHttpClient)
        .build()

    private val retrofitService: GeminiHttpService by lazy {
        retrofit.create(GeminiHttpService::class.java)
    }

    override val geminiHttpRepository: GeminiHttpRepository by lazy {
        NetworkGeminiHttpRepository(retrofitService)
    }
}
