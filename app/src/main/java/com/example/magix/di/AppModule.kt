package com.example.magix.di

import com.example.magix.data.api.GeminiApi
import com.example.magix.data.api.UnsplashApi
import com.example.magix.data.repository.TravelRepository
import com.example.magix.ui.viewmodel.TripViewModel
import com.google.gson.Gson
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

val appModule = module {
    single { Gson() }

    single {
        HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
    }

    single {
        OkHttpClient.Builder()
            .addInterceptor(get<HttpLoggingInterceptor>())
            .build()
    }

    single(named("geminiRetrofit")) {
        Retrofit.Builder()
            .baseUrl("https://generativelanguage.googleapis.com/")
            .client(get())
            .addConverterFactory(GsonConverterFactory.create(get()))
            .build()
    }

    single(named("unsplashRetrofit")) {
        Retrofit.Builder()
            .baseUrl("https://api.unsplash.com/")
            .client(get())
            .addConverterFactory(GsonConverterFactory.create(get()))
            .build()
    }

    single {
        get<Retrofit>(named("geminiRetrofit")).create(GeminiApi::class.java)
    }

    single {
        get<Retrofit>(named("unsplashRetrofit")).create(UnsplashApi::class.java)
    }

    single {
        TravelRepository(get(), get(), get())
    }

    viewModel {
        TripViewModel(get())
    }
}
