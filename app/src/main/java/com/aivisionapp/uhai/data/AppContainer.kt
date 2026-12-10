package com.aivisionapp.uhai.data

import com.aivisionapp.uhai.network.GeminiApiService
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

interface AppContainer
{
    val geminiApiRepository: GeminiApiRepository
}


class DefaultAppContainer : AppContainer {
    private val baseUrl = "https://www.google.com/"

    private val retrofit: Retrofit = Retrofit.Builder()
        .addConverterFactory(Json.asConverterFactory("application/json".toMediaType()))
        .baseUrl(baseUrl)
        .build()

    private val retrofitService: GeminiApiService by lazy {
        retrofit.create(GeminiApiService::class.java)
    }

    override val geminiApiRepository: GeminiApiRepository by lazy {
        NetworkGeminiApiRepository(retrofitService)
    }
}
