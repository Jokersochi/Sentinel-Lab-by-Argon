package com.example.sentinel.domain.engine

import com.example.sentinel.domain.model.Candle
import com.example.sentinel.domain.model.MarketTicker
import com.example.sentinel.domain.model.OrderSide
import com.example.sentinel.domain.model.OrderType
import com.example.sentinel.domain.model.Strategy
import com.example.sentinel.domain.model.StrategyType
import kotlin.math.abs
import kotlin.math.sqrt

class QuantStrategyRunner(
  private val executionEngine: ExecutionEngine
) {

  data class SignalResult(
    val strategyId: String,
    val signal: String, // BUY, SELL, HOLD
    val reason: String
  )

  /**
   * Evaluates all active strategies against latest market telemetry.
   */
  fun evaluateStrategies(
    strategies: List<Strategy>,
    tickers: List<MarketTicker>
  ): List<SignalResult> {
    val results = mutableListOf<SignalResult>()
    val tickerMap = tickers.associateBy { it.symbol }

    for (strategy in strategies) {
      if (!strategy.active) continue

      val ticker = tickerMap[strategy.symbol] ?: continue
      val candles = ticker.candles
      if (candles.size < 20) continue

      val signalResult = when (strategy.type) {
        StrategyType.MOMENTUM_TREND -> evaluateMomentum(strategy, ticker, candles)
        StrategyType.MEAN_REVERSION -> evaluateMeanReversion(strategy, ticker, candles)
        StrategyType.GRID_TRADING -> evaluateGridTrading(strategy, ticker, candles)
        StrategyType.VOLATILITY_BREAKOUT -> evaluateBreakout(strategy, ticker, candles)
        StrategyType.STAT_ARBITRAGE -> evaluateStatArb(strategy, ticker, candles)
      }

      results.add(signalResult)

      // Auto-execute if clear BUY or SELL signal and no conflicting position
      if (signalResult.signal == "BUY" || signalResult.signal == "SELL") {
        val existingPos = executionEngine.positions.firstOrNull { it.symbol == strategy.symbol }
        if (existingPos == null) {
          val side = if (signalResult.signal == "BUY") OrderSide.BUY else OrderSide.SELL
          val allocCash = (executionEngine.account.availableMargin * (strategy.positionSizePct / 100.0)).coerceAtLeast(500.0)
          val totalValue = allocCash * strategy.leverage
          val qty = (totalValue / ticker.price).coerceAtLeast(0.001)

          executionEngine.submitOrder(
            symbol = strategy.symbol,
            side = side,
            type = OrderType.MARKET,
            price = ticker.price,
            quantity = qty,
            leverage = strategy.leverage
          )
        }
      }

      // Check Take-Profit & Stop-Loss for existing positions of this symbol
      val pos = executionEngine.positions.firstOrNull { it.symbol == strategy.symbol }
      if (pos != null) {
        if (pos.unrealizedPnlPercent >= strategy.takeProfitPct) {
          executionEngine.closePosition(pos.id, ticker.price, "TAKE_PROFIT (+${"%.1f".format(pos.unrealizedPnlPercent)}%)")
        } else if (pos.unrealizedPnlPercent <= -strategy.stopLossPct) {
          executionEngine.closePosition(pos.id, ticker.price, "STOP_LOSS (${"%.1f".format(pos.unrealizedPnlPercent)}%)")
        }
      }
    }

    return results
  }

  private fun evaluateMomentum(strategy: Strategy, ticker: MarketTicker, candles: List<Candle>): SignalResult {
    val closes = candles.map { it.close }
    val emaFast = calculateEma(closes, strategy.fastPeriod)
    val emaSlow = calculateEma(closes, strategy.slowPeriod)

    val signal = when {
      emaFast > emaSlow * 1.0015 -> "BUY"
      emaFast < emaSlow * 0.9985 -> "SELL"
      else -> "HOLD"
    }

    return SignalResult(
      strategyId = strategy.id,
      signal = signal,
      reason = "Fast EMA (${"%.2f".format(emaFast)}) vs Slow EMA (${"%.2f".format(emaSlow)})"
    )
  }

  private fun evaluateMeanReversion(strategy: Strategy, ticker: MarketTicker, candles: List<Candle>): SignalResult {
    val closes = candles.map { it.close }
    val rsi = calculateRsi(closes, 14)
    val (upper, lower) = calculateBollingerBands(closes, strategy.fastPeriod, 2.0)
    val current = ticker.price

    val signal = when {
      current <= lower && rsi <= strategy.rsiThreshold -> "BUY"
      current >= upper && rsi >= (100 - strategy.rsiThreshold) -> "SELL"
      else -> "HOLD"
    }

    return SignalResult(
      strategyId = strategy.id,
      signal = signal,
      reason = "RSI (${"%.1f".format(rsi)}) with BB lower=${"%.1f".format(lower)}, upper=${"%.1f".format(upper)}"
    )
  }

  private fun evaluateGridTrading(strategy: Strategy, ticker: MarketTicker, candles: List<Candle>): SignalResult {
    val closes = candles.takeLast(10).map { it.close }
    val avg = closes.average()
    val deviation = (ticker.price - avg) / avg

    val signal = when {
      deviation < -0.015 -> "BUY"
      deviation > 0.015 -> "SELL"
      else -> "HOLD"
    }

    return SignalResult(
      strategyId = strategy.id,
      signal = signal,
      reason = "Grid deviation: ${"%.2f".format(deviation * 100)}% from VWAP"
    )
  }

  private fun evaluateBreakout(strategy: Strategy, ticker: MarketTicker, candles: List<Candle>): SignalResult {
    val recent = candles.takeLast(strategy.fastPeriod)
    val highest = recent.dropLast(1).maxOfOrNull { it.high } ?: ticker.price
    val lowest = recent.dropLast(1).minOfOrNull { it.low } ?: ticker.price

    val signal = when {
      ticker.price > highest -> "BUY"
      ticker.price < lowest -> "SELL"
      else -> "HOLD"
    }

    return SignalResult(
      strategyId = strategy.id,
      signal = signal,
      reason = "Donchian channel breakout: H=${"%.2f".format(highest)}, L=${"%.2f".format(lowest)}"
    )
  }

  private fun evaluateStatArb(strategy: Strategy, ticker: MarketTicker, candles: List<Candle>): SignalResult {
    val closes = candles.takeLast(20).map { it.close }
    val mean = closes.average()
    val variance = closes.sumOf { (it - mean) * (it - mean) } / closes.size
    val stdDev = sqrt(variance).coerceAtLeast(0.001)
    val zScore = (ticker.price - mean) / stdDev

    val signal = when {
      zScore < -1.8 -> "BUY"
      zScore > 1.8 -> "SELL"
      else -> "HOLD"
    }

    return SignalResult(
      strategyId = strategy.id,
      signal = signal,
      reason = "Synthetic spread Z-Score: ${"%.2f".format(zScore)}σ"
    )
  }

  companion object {
    fun calculateEma(prices: List<Double>, period: Int): Double {
      if (prices.isEmpty()) return 0.0
      val k = 2.0 / (period + 1)
      var ema = prices.first()
      for (i in 1 until prices.size) {
        ema = prices[i] * k + ema * (1 - k)
      }
      return ema
    }

    fun calculateRsi(prices: List<Double>, period: Int = 14): Double {
      if (prices.size <= period) return 50.0
      var gains = 0.0
      var losses = 0.0
      val slice = prices.takeLast(period + 1)
      for (i in 0 until period) {
        val diff = slice[i + 1] - slice[i]
        if (diff >= 0) gains += diff else losses += abs(diff)
      }
      val avgGain = gains / period
      val avgLoss = (losses / period).coerceAtLeast(0.0001)
      val rs = avgGain / avgLoss
      return 100.0 - (100.0 / (1.0 + rs))
    }

    fun calculateBollingerBands(prices: List<Double>, period: Int = 20, multiplier: Double = 2.0): Pair<Double, Double> {
      val slice = prices.takeLast(period)
      val sma = slice.average()
      val variance = slice.sumOf { (it - sma) * (it - sma) } / slice.size
      val std = sqrt(variance)
      return (sma + multiplier * std) to (sma - multiplier * std)
    }
  }
}
