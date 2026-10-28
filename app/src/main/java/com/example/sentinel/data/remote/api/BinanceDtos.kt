package com.example.sentinel.data.remote.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class Binance24hTickerDto(
  @Json(name = "symbol") val symbol: String,
  @Json(name = "priceChange") val priceChange: String? = "0.0",
  @Json(name = "priceChangePercent") val priceChangePercent: String? = "0.0",
  @Json(name = "weightedAvgPrice") val weightedAvgPrice: String? = "0.0",
  @Json(name = "prevClosePrice") val prevClosePrice: String? = "0.0",
  @Json(name = "lastPrice") val lastPrice: String? = "0.0",
  @Json(name = "lastQty") val lastQty: String? = "0.0",
  @Json(name = "bidPrice") val bidPrice: String? = "0.0",
  @Json(name = "bidQty") val bidQty: String? = "0.0",
  @Json(name = "askPrice") val askPrice: String? = "0.0",
  @Json(name = "askQty") val askQty: String? = "0.0",
  @Json(name = "openPrice") val openPrice: String? = "0.0",
  @Json(name = "highPrice") val highPrice: String? = "0.0",
  @Json(name = "lowPrice") val lowPrice: String? = "0.0",
  @Json(name = "volume") val volume: String? = "0.0",
  @Json(name = "quoteVolume") val quoteVolume: String? = "0.0",
  @Json(name = "openTime") val openTime: Long? = 0L,
  @Json(name = "closeTime") val closeTime: Long? = 0L
)

@JsonClass(generateAdapter = true)
data class BinanceDepthDto(
  @Json(name = "lastUpdateId") val lastUpdateId: Long = 0L,
  @Json(name = "bids") val bids: List<List<String>> = emptyList(),
  @Json(name = "asks") val asks: List<List<String>> = emptyList()
)
