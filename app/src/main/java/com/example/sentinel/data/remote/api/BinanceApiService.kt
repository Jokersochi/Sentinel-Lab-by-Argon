package com.example.sentinel.data.remote.api

import com.example.sentinel.domain.model.Candle
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface BinanceApiService {

  @GET("api/v3/ticker/24hr")
  suspend fun get24hTicker(
    @Query("symbol") symbol: String
  ): Response<Binance24hTickerDto>

  @GET("api/v3/ticker/24hr")
  suspend fun getAll24hTickers(): Response<List<Binance24hTickerDto>>

  @GET("api/v3/depth")
  suspend fun getOrderBook(
    @Query("symbol") symbol: String,
    @Query("limit") limit: Int = 10
  ): Response<BinanceDepthDto>

  @GET("api/v3/klines")
  suspend fun getKlines(
    @Query("symbol") symbol: String,
    @Query("interval") interval: String = "1h",
    @Query("limit") limit: Int = 60
  ): Response<List<Candle>>

  @GET("api/v3/ping")
  suspend fun ping(): Response<Unit>
}
