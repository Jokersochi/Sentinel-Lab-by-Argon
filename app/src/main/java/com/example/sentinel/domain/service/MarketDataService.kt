package com.example.sentinel.domain.service

import com.example.sentinel.data.remote.api.BinanceApiService
import com.example.sentinel.data.remote.api.RetrofitClient
import com.example.sentinel.domain.model.AssetCategory
import com.example.sentinel.domain.model.Candle
import com.example.sentinel.domain.model.MarketIndicators
import com.example.sentinel.domain.model.MarketTicker
import com.example.sentinel.domain.model.OrderBook
import com.example.sentinel.domain.model.OrderBookLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

interface MarketDataService {
  suspend fun fetchLiveTicker(symbol: String): Result<MarketTicker>
  suspend fun fetchAllLiveTickers(symbols: List<String>): Result<List<MarketTicker>>
  suspend fun fetchOrderBook(symbol: String, limit: Int = 10): Result<OrderBook>
  suspend fun fetchHistoricalCandles(symbol: String, interval: String = "1h", limit: Int = 60): Result<List<Candle>>
  fun computeMarketIndicators(
    symbol: String,
    currentPrice: Double,
    candles: List<Candle>,
    interval: String = "1h"
  ): MarketIndicators
}

class BinanceMarketDataService(
  private val api: BinanceApiService = RetrofitClient.apiService
) : MarketDataService {

  override suspend fun fetchLiveTicker(symbol: String): Result<MarketTicker> = withContext(Dispatchers.IO) {
    runCatching {
      val binanceSymbol = toBinanceSymbol(symbol)
      val response = api.get24hTicker(binanceSymbol)
      if (!response.isSuccessful || response.body() == null) {
        throw IllegalStateException("API error: ${response.code()} ${response.message()}")
      }
      val dto = response.body()!!
      val price = dto.lastPrice?.toDoubleOrNull() ?: 0.0
      val change = dto.priceChange?.toDoubleOrNull() ?: 0.0
      val changePct = dto.priceChangePercent?.toDoubleOrNull() ?: 0.0
      val high = dto.highPrice?.toDoubleOrNull() ?: price
      val low = dto.lowPrice?.toDoubleOrNull() ?: price
      val volume = dto.quoteVolume?.toDoubleOrNull() ?: 0.0

      MarketTicker(
        symbol = symbol,
        name = getDisplayName(symbol),
        category = AssetCategory.CRYPTO,
        price = price,
        change24h = change,
        changePercent24h = changePct,
        high24h = high,
        low24h = low,
        volume24h = volume
      )
    }
  }

  override suspend fun fetchAllLiveTickers(symbols: List<String>): Result<List<MarketTicker>> = withContext(Dispatchers.IO) {
    runCatching {
      symbols.mapNotNull { sym ->
        fetchLiveTicker(sym).getOrNull()
      }
    }
  }

  override suspend fun fetchOrderBook(symbol: String, limit: Int): Result<OrderBook> = withContext(Dispatchers.IO) {
    runCatching {
      val binanceSymbol = toBinanceSymbol(symbol)
      val response = api.getOrderBook(binanceSymbol, limit)
      if (!response.isSuccessful || response.body() == null) {
        throw IllegalStateException("API error: ${response.code()} ${response.message()}")
      }
      val dto = response.body()!!

      var cumBid = 0.0
      val bids = dto.bids.map { level ->
        val price = level.getOrNull(0)?.toDoubleOrNull() ?: 0.0
        val size = level.getOrNull(1)?.toDoubleOrNull() ?: 0.0
        cumBid += size
        OrderBookLevel(price = price, size = size, total = cumBid)
      }

      var cumAsk = 0.0
      val asks = dto.asks.map { level ->
        val price = level.getOrNull(0)?.toDoubleOrNull() ?: 0.0
        val size = level.getOrNull(1)?.toDoubleOrNull() ?: 0.0
        cumAsk += size
        OrderBookLevel(price = price, size = size, total = cumAsk)
      }

      val spread = if (asks.isNotEmpty() && bids.isNotEmpty()) {
        max(0.0, asks.first().price - bids.first().price)
      } else 0.0

      val totalDepth = cumBid + cumAsk
      val imbalance = if (totalDepth > 0) cumBid / totalDepth else 0.5

      OrderBook(
        symbol = symbol,
        bids = bids,
        asks = asks,
        spread = spread,
        imbalanceRatio = imbalance
      )
    }
  }

  override suspend fun fetchHistoricalCandles(symbol: String, interval: String, limit: Int): Result<List<Candle>> = withContext(Dispatchers.IO) {
    runCatching {
      val binanceSymbol = toBinanceSymbol(symbol)
      val response = api.getKlines(binanceSymbol, interval, limit)
      if (!response.isSuccessful || response.body() == null) {
        throw IllegalStateException("API error: ${response.code()} ${response.message()}")
      }
      response.body()!!
    }
  }

  override fun computeMarketIndicators(
    symbol: String,
    currentPrice: Double,
    candles: List<Candle>,
    interval: String
  ): MarketIndicators {
    if (candles.isEmpty()) {
      return MarketIndicators(
        symbol = symbol,
        interval = interval,
        candleCount = 0,
        currentPrice = currentPrice,
        rsi14 = 50.0,
        ema9 = currentPrice,
        ema21 = currentPrice,
        ema50 = currentPrice,
        macdLine = 0.0,
        macdSignal = 0.0,
        macdHistogram = 0.0,
        bollingerUpper = currentPrice * 1.02,
        bollingerMiddle = currentPrice,
        bollingerLower = currentPrice * 0.98,
        bollingerBandwidthPct = 4.0,
        bollingerPercentB = 0.5,
        atr14 = currentPrice * 0.015,
        volatilityAnnualizedPct = 35.0,
        vwap = currentPrice,
        pivotPoint = currentPrice,
        resistance1 = currentPrice * 1.01,
        support1 = currentPrice * 0.99,
        consensusSignal = "NEUTRAL",
        consensusScore = 0
      )
    }

    val closes = candles.map { it.close }
    val highs = candles.map { it.high }
    val lows = candles.map { it.low }
    val volumes = candles.map { it.volume }

    // 1. Moving Averages & Historical EMA Series
    val ema9Series = calculateEmaSeries(closes, 9)
    val ema21Series = calculateEmaSeries(closes, 21)
    val ema50Series = calculateEmaSeries(closes, 50)
    val ema9 = ema9Series.lastOrNull() ?: currentPrice
    val ema21 = ema21Series.lastOrNull() ?: currentPrice
    val ema50 = ema50Series.lastOrNull() ?: currentPrice
    val sma20 = closes.takeLast(20).average()

    // 2. MACD (12, 26, 9) & Historical Histogram Series
    val ema12Series = calculateEmaSeries(closes, 12)
    val ema26Series = calculateEmaSeries(closes, 26)
    val macdLineSeries = closes.indices.map { i -> ema12Series[i] - ema26Series[i] }
    val macdSignalSeries = calculateEmaSeries(macdLineSeries, 9)
    val macdHistSeries = closes.indices.map { i -> macdLineSeries[i] - macdSignalSeries[i] }

    val macdLine = macdLineSeries.lastOrNull() ?: 0.0
    val macdSignal = macdSignalSeries.lastOrNull() ?: 0.0
    val macdHist = macdHistSeries.lastOrNull() ?: 0.0

    // 3. RSI 14 & Historical RSI Series
    val rsiSeries = calculateRsiSeries(closes, 14)
    val rsi = rsiSeries.lastOrNull() ?: 50.0

    // 4. Bollinger Bands (20, 2) & Historical Band Series
    val bbUpperSeries = mutableListOf<Double>()
    val bbLowerSeries = mutableListOf<Double>()
    for (i in closes.indices) {
      val window = closes.subList(max(0, i - 19), i + 1)
      val mean = window.average()
      val v = window.sumOf { (it - mean) * (it - mean) } / window.size.coerceAtLeast(1)
      val sd = sqrt(v)
      bbUpperSeries.add(mean + 2.0 * sd)
      bbLowerSeries.add(mean - 2.0 * sd)
    }

    val bbUpper = bbUpperSeries.lastOrNull() ?: (sma20 * 1.02)
    val bbLower = bbLowerSeries.lastOrNull() ?: (sma20 * 0.98)
    val bbBandwidth = if (sma20 > 0) ((bbUpper - bbLower) / sma20) * 100.0 else 0.0
    val bbRange = (bbUpper - bbLower).coerceAtLeast(0.0001)
    val bbPercentB = ((currentPrice - bbLower) / bbRange).coerceIn(0.0, 1.0)

    // 5. ATR 14 (Average True Range)
    val atr = calculateAtr(highs, lows, closes, 14)

    // 6. Annualized Volatility
    val returns = mutableListOf<Double>()
    for (i in 1 until closes.size) {
      if (closes[i - 1] > 0) {
        returns.add(ln(closes[i] / closes[i - 1]))
      }
    }
    val avgRet = if (returns.isNotEmpty()) returns.average() else 0.0
    val retVar = if (returns.isNotEmpty()) returns.sumOf { (it - avgRet) * (it - avgRet) } / returns.size else 0.0
    val annualizedVol = sqrt(retVar) * sqrt(365.0 * 24.0) * 100.0

    // 7. VWAP
    var sumPV = 0.0
    var sumV = 0.0
    for (i in candles.indices) {
      val typical = (highs[i] + lows[i] + closes[i]) / 3.0
      sumPV += typical * volumes[i]
      sumV += volumes[i]
    }
    val vwap = if (sumV > 0) sumPV / sumV else currentPrice

    // 8. Pivot Points (Classic)
    val lastH = highs.last()
    val lastL = lows.last()
    val lastC = closes.last()
    val pivot = (lastH + lastL + lastC) / 3.0
    val r1 = (2.0 * pivot) - lastL
    val s1 = (2.0 * pivot) - lastH

    // 9. Technical Consensus Scoring (-100 to +100) & Category Signals
    var score = 0
    if (rsi < 30) score += 25 else if (rsi > 70) score -= 25
    if (rsi in 45.0..65.0) score += 10
    if (currentPrice > ema21) score += 20 else score -= 20
    if (ema9 > ema21) score += 20 else score -= 20
    if (macdHist > 0) score += 20 else score -= 20
    if (currentPrice > vwap) score += 15 else score -= 15

    score = score.coerceIn(-100, 100)
    val consensus = when {
      score >= 50 -> "STRONG BUY"
      score in 15..49 -> "BUY"
      score in -14..14 -> "NEUTRAL"
      score in -49..-15 -> "SELL"
      else -> "STRONG SELL"
    }

    val trendSig = when {
      ema9 > ema21 && currentPrice > ema50 -> "BULLISH"
      ema9 < ema21 && currentPrice < ema50 -> "BEARISH"
      else -> "NEUTRAL"
    }
    val oscSig = when {
      rsi < 32 || (macdHist > 0 && rsi < 65) -> "BULLISH"
      rsi > 68 || (macdHist < 0 && rsi > 35) -> "BEARISH"
      else -> "NEUTRAL"
    }
    val volSig = when {
      currentPrice > vwap * 1.002 -> "BULLISH"
      currentPrice < vwap * 0.998 -> "BEARISH"
      else -> "NEUTRAL"
    }

    return MarketIndicators(
      symbol = symbol,
      timestamp = System.currentTimeMillis(),
      interval = interval,
      candleCount = candles.size,
      currentPrice = currentPrice,
      rsi14 = rsi,
      ema9 = ema9,
      ema21 = ema21,
      ema50 = ema50,
      macdLine = macdLine,
      macdSignal = macdSignal,
      macdHistogram = macdHist,
      bollingerUpper = bbUpper,
      bollingerMiddle = sma20,
      bollingerLower = bbLower,
      bollingerBandwidthPct = bbBandwidth,
      bollingerPercentB = bbPercentB,
      atr14 = atr,
      volatilityAnnualizedPct = annualizedVol,
      vwap = vwap,
      pivotPoint = pivot,
      resistance1 = r1,
      support1 = s1,
      consensusSignal = consensus,
      consensusScore = score,
      trendSignal = trendSig,
      oscillatorSignal = oscSig,
      volumeSignal = volSig,
      rsiHistory = rsiSeries.takeLast(40),
      macdHistogramHistory = macdHistSeries.takeLast(40),
      ema9History = ema9Series.takeLast(40),
      ema21History = ema21Series.takeLast(40),
      bollingerUpperHistory = bbUpperSeries.takeLast(40),
      bollingerLowerHistory = bbLowerSeries.takeLast(40)
    )
  }

  private fun calculateEmaSeries(prices: List<Double>, period: Int): List<Double> {
    if (prices.isEmpty()) return emptyList()
    val k = 2.0 / (period + 1)
    val series = ArrayList<Double>(prices.size)
    var ema = prices.first()
    series.add(ema)
    for (i in 1 until prices.size) {
      ema = (prices[i] * k) + (ema * (1.0 - k))
      series.add(ema)
    }
    return series
  }

  private fun calculateRsiSeries(prices: List<Double>, period: Int = 14): List<Double> {
    if (prices.isEmpty()) return emptyList()
    val series = ArrayList<Double>(prices.size)
    for (idx in prices.indices) {
      if (idx < period) {
        val sub = prices.subList(0, idx + 1)
        series.add(calculateRsi(sub, max(1, idx)))
      } else {
        val sub = prices.subList(idx - period, idx + 1)
        series.add(calculateRsi(sub, period))
      }
    }
    return series
  }

  private fun calculateRsi(prices: List<Double>, period: Int = 14): Double {
    if (prices.size <= 1) return 50.0
    val actualPeriod = min(period, prices.size - 1).coerceAtLeast(1)
    var gains = 0.0
    var losses = 0.0
    val slice = prices.takeLast(actualPeriod + 1)
    for (i in 0 until actualPeriod) {
      val diff = slice[i + 1] - slice[i]
      if (diff >= 0) gains += diff else losses += abs(diff)
    }
    val avgGain = gains / actualPeriod
    val avgLoss = (losses / actualPeriod).coerceAtLeast(0.0001)
    val rs = avgGain / avgLoss
    return 100.0 - (100.0 / (1.0 + rs))
  }

  private fun calculateAtr(highs: List<Double>, lows: List<Double>, closes: List<Double>, period: Int = 14): Double {
    if (highs.size < 2) return 0.0
    val trs = mutableListOf<Double>()
    for (i in 1 until highs.size) {
      val tr = max(highs[i] - lows[i], max(abs(highs[i] - closes[i - 1]), abs(lows[i] - closes[i - 1])))
      trs.add(tr)
    }
    return trs.takeLast(period).average()
  }

  private fun toBinanceSymbol(symbol: String): String {
    return symbol.replace("/", "").replace("-", "").uppercase()
  }

  private fun getDisplayName(symbol: String): String {
    return when (symbol.uppercase()) {
      "BTC/USDT", "BTCUSDT" -> "Bitcoin"
      "ETH/USDT", "ETHUSDT" -> "Ethereum"
      "SOL/USDT", "SOLUSDT" -> "Solana"
      "NVDA" -> "NVIDIA Corp."
      "SPY" -> "SPDR S&P 500"
      "XAU/USD", "XAUUSDT" -> "Gold Spot"
      else -> symbol
    }
  }

  private fun getAssetCategory(symbol: String): AssetCategory {
    return when {
      symbol.contains("BTC") || symbol.contains("ETH") || symbol.contains("SOL") -> AssetCategory.CRYPTO
      symbol.contains("NVDA") || symbol.contains("SPY") || symbol.contains("AAPL") -> AssetCategory.EQUITY
      symbol.contains("XAU") || symbol.contains("GOLD") -> AssetCategory.COMMODITY
      else -> AssetCategory.CRYPTO
    }
  }
}
