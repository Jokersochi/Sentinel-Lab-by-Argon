package com.example.sentinel.data.remote.api

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
  const val BASE_URL = "https://data-api.binance.vision/"

  private val loggingInterceptor: HttpLoggingInterceptor by lazy {
    HttpLoggingInterceptor().apply {
      level = HttpLoggingInterceptor.Level.BASIC
    }
  }

  val okHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .addInterceptor(loggingInterceptor)
      .addInterceptor { chain ->
        val request = chain.request().newBuilder()
          .header("User-Agent", "Sentinel-Markets-Lab/1.0 (Android; Kotlin)")
          .header("Accept", "application/json")
          .build()
        chain.proceed(request)
      }
      .connectTimeout(10, TimeUnit.SECONDS)
      .readTimeout(10, TimeUnit.SECONDS)
      .writeTimeout(10, TimeUnit.SECONDS)
      .retryOnConnectionFailure(true)
      .build()
  }

  val moshi: Moshi by lazy {
    Moshi.Builder()
      .add(BinanceKlineAdapter())
      .addLast(KotlinJsonAdapterFactory())
      .build()
  }

  val retrofit: Retrofit by lazy {
    Retrofit.Builder()
      .baseUrl(BASE_URL)
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
  }

  val apiService: BinanceApiService by lazy {
    retrofit.create(BinanceApiService::class.java)
  }
}
