package com.aivisionapp.uhai.data

import com.aivisionapp.uhai.network.GeminiApiService

interface GeminiApiRepository {
}


class NetworkGeminiApiRepository(
    private val geminiApiService: GeminiApiService
) : GeminiApiRepository {
    //override suspend fun get(): List<Result> = geminiApiService.get()
}
