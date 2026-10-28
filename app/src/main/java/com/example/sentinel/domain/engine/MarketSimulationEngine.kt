package com.example.sentinel.domain.engine

import com.example.sentinel.domain.model.AssetCategory
import com.example.sentinel.domain.model.Candle
import com.example.sentinel.domain.model.MarketRegime
import com.example.sentinel.domain.model.MarketRegimeType
import com.example.sentinel.domain.model.MarketTicker
import com.example.sentinel.domain.model.OrderBook
import com.example.sentinel.domain.model.OrderBookLevel
import java.util.Random
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

class MarketSimulationEngine {
  private val random = Random(42L)

  private val initialTickers = listOf(
    MarketTicker(
      symbol = "BTC/USDT",
      name = "Bitcoin",
      category = AssetCategory.CRYPTO,
      price = 68450.0,
      change24h = 1840.0,
      changePercent24h = 2.76,
      high24h = 69200.0,
      low24h = 66100.0,
      volume24h = 2841050000.0,
      candles = generateInitialCandles(68450.0, 0.015, 60)
    ),
    MarketTicker(
      symbol = "ETH/USDT",
      name = "Ethereum",
      category = AssetCategory.CRYPTO,
      price = 3520.0,
      change24h = -42.5,
      changePercent24h = -1.19,
      high24h = 3610.0,
      low24h = 3480.0,
      volume24h = 1420800000.0,
      candles = generateInitialCandles(3520.0, 0.022, 60)
    ),
    MarketTicker(
      symbol = "SOL/USDT",
      name = "Solana",
      category = AssetCategory.CRYPTO,
      price = 178.4,
      change24h = 8.6,
      changePercent24h = 5.06,
      high24h = 182.5,
      low24h = 168.2,
      volume24h = 890400000.0,
      candles = generateInitialCandles(178.4, 0.035, 60)
    ),
    MarketTicker(
      symbol = "NVDA",
      name = "NVIDIA Corp.",
      category = AssetCategory.EQUITY,
      price = 128.50,
      change24h = 3.80,
      changePercent24h = 3.05,
      high24h = 130.40,
      low24h = 125.10,
      volume24h = 4920000000.0,
      candles = generateInitialCandles(128.50, 0.018, 60)
    ),
    MarketTicker(
      symbol = "SPY",
      name = "SPDR S&P 500",
      category = AssetCategory.EQUITY,
      price = 564.20,
      change24h = 2.10,
      changePercent24h = 0.37,
      high24h = 565.80,
      low24h = 561.40,
      volume24h = 15300000000.0,
      candles = generateInitialCandles(564.20, 0.008, 60)
    ),
    MarketTicker(
      symbol = "XAU/USD",
      name = "Gold Spot",
      category = AssetCategory.COMMODITY,
      price = 2652.80,
      change24h = 14.20,
      changePercent24h = 0.54,
      high24h = 2664.00,
      low24h = 2638.50,
      volume24h = 7800000000.0,
      candles = generateInitialCandles(2652.80, 0.006, 60)
    )
  )

  private val tickersMap = initialTickers.associateBy { it.symbol }.toMutableMap()

  fun getAllTickers(): List<MarketTicker> = tickersMap.values.toList()

  fun getTicker(symbol: String): MarketTicker = tickersMap[symbol] ?: tickersMap["BTC/USDT"]!!

  /**
   * Generates a new market tick with realistic Brownian motion and jumps.
   */
  fun nextTick(): List<MarketTicker> {
    val updated = tickersMap.mapValues { (_, ticker) ->
      val vol = when (ticker.category) {
        AssetCategory.CRYPTO -> 0.0018
        AssetCategory.EQUITY -> 0.0009
        AssetCategory.COMMODITY -> 0.0005
        AssetCategory.FOREX -> 0.0004
      }
      val z = random.nextGaussian()
      val jump = if (random.nextDouble() < 0.03) (random.nextDouble() - 0.5) * 0.012 else 0.0
      val returnPct = (z * vol) + jump
      val newPrice = (ticker.price * (1.0 + returnPct)).coerceAtLeast(0.01)

      val priceDiff = newPrice - ticker.price
      val newHigh = max(ticker.high24h, newPrice)
      val newLow = min(ticker.low24h, newPrice)
      val new24hChange = ticker.change24h + priceDiff
      val openBase = ticker.high24h - (ticker.high24h - ticker.low24h) * 0.5
      val newPct = if (openBase > 0) (new24hChange / openBase) * 100.0 else 0.0

      // Update current candle or push new one
      val candles = ticker.candles.toMutableList()
      if (candles.isNotEmpty()) {
        val last = candles.last()
        val updatedLast = last.copy(
          high = max(last.high, newPrice),
          low = min(last.low, newPrice),
          close = newPrice,
          volume = last.volume + (abs(priceDiff) * 50.0 + 10.0)
        )
        candles[candles.size - 1] = updatedLast

        // Append new candle periodically
        if (candles.size < 60 || random.nextDouble() < 0.15) {
          if (candles.size >= 80) candles.removeAt(0)
          candles.add(
            Candle(
              timestamp = System.currentTimeMillis(),
              open = newPrice,
              high = newPrice,
              low = newPrice,
              close = newPrice,
              volume = 10.0
            )
          )
        }
      }

      ticker.copy(
        price = newPrice,
        change24h = new24hChange,
        changePercent24h = newPct,
        high24h = newHigh,
        low24h = newLow,
        candles = candles
      )
    }

    tickersMap.putAll(updated)
    return tickersMap.values.toList()
  }

  /**
   * Builds an L2 Order Book snapshot around current mid price.
   */
  fun generateOrderBook(symbol: String): OrderBook {
    val ticker = getTicker(symbol)
    val mid = ticker.price
    val spreadPct = when (ticker.category) {
      AssetCategory.CRYPTO -> 0.0004
      AssetCategory.EQUITY -> 0.0002
      else -> 0.0001
    }
    val halfSpread = mid * spreadPct

    val bids = mutableListOf<OrderBookLevel>()
    val asks = mutableListOf<OrderBookLevel>()

    var cumBid = 0.0
    var cumAsk = 0.0

    for (i in 1..8) {
      val bidPrice = mid - halfSpread - (i * mid * 0.0003 * (0.8 + random.nextDouble() * 0.4))
      val bidSize = (1.5 + random.nextDouble() * 4.0) * (if (ticker.price > 1000) 1.0 else 25.0)
      cumBid += bidSize
      bids.add(OrderBookLevel(price = bidPrice, size = bidSize, total = cumBid))

      val askPrice = mid + halfSpread + (i * mid * 0.0003 * (0.8 + random.nextDouble() * 0.4))
      val askSize = (1.5 + random.nextDouble() * 4.0) * (if (ticker.price > 1000) 1.0 else 25.0)
      cumAsk += askSize
      asks.add(OrderBookLevel(price = askPrice, size = askSize, total = cumAsk))
    }

    val imbalance = cumBid / (cumBid + cumAsk)
    return OrderBook(
      symbol = symbol,
      bids = bids,
      asks = asks,
      spread = asks.first().price - bids.first().price,
      imbalanceRatio = imbalance
    )
  }

  fun detectMarketRegime(symbol: String): MarketRegime {
    val ticker = getTicker(symbol)
    val candles = ticker.candles
    if (candles.size < 14) {
      return MarketRegime(
        symbol = symbol,
        type = MarketRegimeType.BULL_TREND,
        confidencePct = 78,
        volatilityAnnualized = 38.5,
        adxTrendStrength = 28.4,
        rsi = 56.2,
        macdSignal = "BULLISH CROSS",
        orderFlowBias = "BUYERS DOMINATING"
      )
    }

    // Compute simple RSI
    var gains = 0.0
    var losses = 0.0
    for (i in (candles.size - 14) until (candles.size - 1)) {
      val diff = candles[i + 1].close - candles[i].close
      if (diff >= 0) gains += diff else losses += abs(diff)
    }
    val avgGain = gains / 14.0
    val avgLoss = (losses / 14.0).coerceAtLeast(0.0001)
    val rs = avgGain / avgLoss
    val rsi = 100.0 - (100.0 / (1.0 + rs))

    // Determine regime
    val first = candles[candles.size - 14].close
    val last = candles.last().close
    val pctDiff = (last - first) / first

    val type = when {
      pctDiff > 0.02 && rsi > 55 -> MarketRegimeType.BULL_TREND
      pctDiff < -0.02 && rsi < 45 -> MarketRegimeType.BEAR_TREND
      abs(pctDiff) < 0.015 && rsi in 42.0..58.0 -> MarketRegimeType.CHOPPY_RANGE
      else -> MarketRegimeType.VOLATILE_EXPANSION
    }

    val conf = 65 + (random.nextDouble() * 28).roundToInt()
    val vol = 24.0 + (random.nextDouble() * 32.0)
    val adx = 18.0 + (random.nextDouble() * 30.0)

    return MarketRegime(
      symbol = symbol,
      type = type,
      confidencePct = conf,
      volatilityAnnualized = vol,
      adxTrendStrength = adx,
      rsi = rsi,
      macdSignal = if (rsi > 50) "BULLISH CONVERGENCE" else "BEARISH DIVERGENCE",
      orderFlowBias = if (rsi > 50) "+14.2% NET BUY DELTA" else "-8.5% NET SELL DELTA"
    )
  }

  companion object {
    fun generateInitialCandles(basePrice: Double, vol: Double, count: Int): List<Candle> {
      val rand = Random(basePrice.toLong())
      val list = mutableListOf<Candle>()
      var current = basePrice * (1.0 - (vol * count * 0.15))
      var time = System.currentTimeMillis() - (count * 60000L)

      for (i in 0 until count) {
        val change = (rand.nextGaussian() * vol * 0.4)
        val open = current
        val close = open * (1.0 + change)
        val high = max(open, close) * (1.0 + rand.nextDouble() * vol * 0.25)
        val low = min(open, close) * (1.0 - rand.nextDouble() * vol * 0.25)
        val volume = 150.0 + rand.nextDouble() * 850.0

        list.add(
          Candle(
            timestamp = time,
            open = open,
            high = high,
            low = low,
            close = close,
            volume = volume
          )
        )
        current = close
        time += 60000L
      }
      return list
    }
  }
}
