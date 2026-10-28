package com.example.sentinel.domain.engine

import com.example.sentinel.domain.model.BacktestResult
import com.example.sentinel.domain.model.Candle
import com.example.sentinel.domain.model.OrderSide
import com.example.sentinel.domain.model.Strategy
import com.example.sentinel.domain.model.StrategyType
import java.util.Random
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class MonteCarloResult(
  val simulatedPaths: List<List<Double>>, // 50 paths of equity curves
  val var95Pct: Double, // 95% Value at Risk
  val expectedReturnPct: Double,
  val worstCaseDrawdownPct: Double,
  val probabilityOfProfitPct: Double
)

class BacktestingEngine {
  private val random = Random(1337L)

  data class Scenario(
    val id: String,
    val name: String,
    val description: String,
    val defaultSymbol: String,
    val candles: List<Candle>
  )

  val scenarios = listOf(
    createScenario(
      id = "scen_bull",
      name = "2024 Bull Expansion",
      description = "Strong multi-month uptrend with aggressive momentum continuation (+52%).",
      defaultSymbol = "BTC/USDT",
      basePrice = 42000.0,
      trendSlope = 0.0035,
      volatility = 0.016,
      bars = 160
    ),
    createScenario(
      id = "scen_crash",
      name = "Black Swan Flash Crash",
      description = "Sudden cascading liquidation drop of -36% followed by explosive volatility bounce.",
      defaultSymbol = "ETH/USDT",
      basePrice = 3800.0,
      trendSlope = -0.001,
      volatility = 0.038,
      bars = 160,
      hasCrash = true
    ),
    createScenario(
      id = "scen_chop",
      name = "High-Vol Choppy Range",
      description = "Mean-reverting consolidation range testing support and resistance bounds.",
      defaultSymbol = "SOL/USDT",
      basePrice = 145.0,
      trendSlope = 0.0001,
      volatility = 0.025,
      bars = 160,
      isOscillating = true
    ),
    createScenario(
      id = "scen_breakout",
      name = "Tech Breakout Rally",
      description = "Tightening consolidation squeeze leading to successive explosive breakout legs.",
      defaultSymbol = "NVDA",
      basePrice = 105.0,
      trendSlope = 0.0028,
      volatility = 0.021,
      bars = 160
    )
  )

  /**
   * Runs backtest simulation for a strategy over chosen scenario.
   */
  fun runBacktest(
    strategy: Strategy,
    scenario: Scenario,
    initialCapital: Double = 100000.0
  ): BacktestResult {
    var cash = initialCapital
    var positionSide: OrderSide? = null
    var positionQty = 0.0
    var positionEntryPrice = 0.0

    val equityCurve = mutableListOf<Double>()
    equityCurve.add(cash)

    var totalTrades = 0
    var winningTrades = 0
    var losingTrades = 0
    var grossProfits = 0.0
    var grossLosses = 0.0

    val candles = scenario.candles
    val closes = mutableListOf<Double>()

    var peakEquity = initialCapital
    var maxDrawdownPct = 0.0
    val periodReturns = mutableListOf<Double>()

    for (i in candles.indices) {
      val candle = candles[i]
      closes.add(candle.close)

      // Mark current equity
      val currentVal = if (positionQty > 0.0 && positionSide != null) {
        val unrealized = if (positionSide == OrderSide.BUY) {
          (candle.close - positionEntryPrice) * positionQty
        } else {
          (positionEntryPrice - candle.close) * positionQty
        }
        cash + unrealized
      } else {
        cash
      }

      equityCurve.add(currentVal)
      peakEquity = max(peakEquity, currentVal)
      val dd = if (peakEquity > 0) ((peakEquity - currentVal) / peakEquity) * 100.0 else 0.0
      maxDrawdownPct = max(maxDrawdownPct, dd)

      if (equityCurve.size >= 2) {
        val prev = equityCurve[equityCurve.size - 2]
        if (prev > 0) {
          periodReturns.add((currentVal - prev) / prev)
        }
      }

      if (closes.size < 25) continue

      // Strategy signals
      val fastEma = QuantStrategyRunner.calculateEma(closes, strategy.fastPeriod)
      val slowEma = QuantStrategyRunner.calculateEma(closes, strategy.slowPeriod)
      val rsi = QuantStrategyRunner.calculateRsi(closes, 14)
      val (bbUpper, bbLower) = QuantStrategyRunner.calculateBollingerBands(closes, strategy.fastPeriod, 2.0)

      var signal = "HOLD"
      when (strategy.type) {
        StrategyType.MOMENTUM_TREND -> {
          if (fastEma > slowEma * 1.002) signal = "BUY"
          else if (fastEma < slowEma * 0.998) signal = "SELL"
        }
        StrategyType.MEAN_REVERSION -> {
          if (candle.close <= bbLower && rsi <= strategy.rsiThreshold) signal = "BUY"
          else if (candle.close >= bbUpper && rsi >= (100 - strategy.rsiThreshold)) signal = "SELL"
        }
        StrategyType.GRID_TRADING -> {
          val avg = closes.takeLast(10).average()
          if (candle.close < avg * 0.985) signal = "BUY"
          else if (candle.close > avg * 1.015) signal = "SELL"
        }
        StrategyType.VOLATILITY_BREAKOUT -> {
          val highest = closes.takeLast(strategy.fastPeriod).dropLast(1).maxOrNull() ?: candle.close
          if (candle.close > highest) signal = "BUY" else if (rsi < 45) signal = "SELL"
        }
        StrategyType.STAT_ARBITRAGE -> {
          val mean = closes.takeLast(20).average()
          val diff = (candle.close - mean) / mean
          if (diff < -0.02) signal = "BUY" else if (diff > 0.02) signal = "SELL"
        }
      }

      // Check TP/SL for active position
      if (positionQty > 0.0 && positionSide != null) {
        val unrealizedPct = if (positionSide == OrderSide.BUY) {
          ((candle.close - positionEntryPrice) / positionEntryPrice) * 100.0 * strategy.leverage
        } else {
          ((positionEntryPrice - candle.close) / positionEntryPrice) * 100.0 * strategy.leverage
        }

        val hitTp = unrealizedPct >= strategy.takeProfitPct
        val hitSl = unrealizedPct <= -strategy.stopLossPct

        if (hitTp || hitSl || (signal != "HOLD" && signal != positionSide.name)) {
          // Close position
          val pnl = if (positionSide == OrderSide.BUY) {
            (candle.close - positionEntryPrice) * positionQty
          } else {
            (positionEntryPrice - candle.close) * positionQty
          }
          val fee = candle.close * positionQty * 0.0006
          val net = pnl - fee
          cash += net
          totalTrades++
          if (net > 0) {
            winningTrades++
            grossProfits += net
          } else {
            losingTrades++
            grossLosses += abs(net)
          }

          positionQty = 0.0
          positionSide = null
        }
      }

      // Open new position
      if (positionQty == 0.0 && (signal == "BUY" || signal == "SELL")) {
        val side = if (signal == "BUY") OrderSide.BUY else OrderSide.SELL
        val alloc = cash * (strategy.positionSizePct / 100.0) * strategy.leverage
        positionQty = alloc / candle.close
        positionEntryPrice = candle.close
        positionSide = side
        cash -= (alloc * 0.0006) // Entry fee
      }
    }

    // Force close any remaining position at end
    if (positionQty > 0.0 && positionSide != null) {
      val lastClose = candles.last().close
      val pnl = if (positionSide == OrderSide.BUY) {
        (lastClose - positionEntryPrice) * positionQty
      } else {
        (positionEntryPrice - lastClose) * positionQty
      }
      cash += pnl
      totalTrades++
      if (pnl > 0) { winningTrades++; grossProfits += pnl } else { losingTrades++; grossLosses += abs(pnl) }
    }

    val finalCapital = cash
    val totalReturnPct = ((finalCapital - initialCapital) / initialCapital) * 100.0
    val winRatePct = if (totalTrades > 0) (winningTrades.toDouble() / totalTrades) * 100.0 else 0.0
    val profitFactor = if (grossLosses > 0) grossProfits / grossLosses else if (grossProfits > 0) 9.99 else 0.0

    // Compute Sharpe & Sortino ratios
    val avgReturn = if (periodReturns.isNotEmpty()) periodReturns.average() else 0.0
    val variance = if (periodReturns.isNotEmpty()) periodReturns.sumOf { (it - avgReturn) * (it - avgReturn) } / periodReturns.size else 0.0
    val stdDev = sqrt(variance).coerceAtLeast(0.0001)
    val sharpeRatio = ((avgReturn * 252) / (stdDev * sqrt(252.0))).coerceIn(-5.0, 10.0)

    val downsideReturns = periodReturns.filter { it < 0.0 }
    val downsideVar = if (downsideReturns.isNotEmpty()) downsideReturns.sumOf { it * it } / periodReturns.size else 0.0001
    val downsideDev = sqrt(downsideVar).coerceAtLeast(0.0001)
    val sortinoRatio = ((avgReturn * 252) / (downsideDev * sqrt(252.0))).coerceIn(-5.0, 15.0)

    return BacktestResult(
      id = "BT-" + UUID.randomUUID().toString().take(8).uppercase(),
      strategyName = strategy.name,
      symbol = scenario.defaultSymbol,
      scenarioName = scenario.name,
      initialCapital = initialCapital,
      finalCapital = finalCapital,
      totalReturnPct = totalReturnPct,
      cagrPct = totalReturnPct * 1.8, // Projected annualized
      sharpeRatio = sharpeRatio,
      sortinoRatio = sortinoRatio,
      maxDrawdownPct = maxDrawdownPct,
      winRatePct = winRatePct,
      profitFactor = profitFactor,
      totalTrades = totalTrades,
      winningTrades = winningTrades,
      losingTrades = losingTrades,
      equityCurve = equityCurve
    )
  }

  /**
   * Runs Monte Carlo simulation of 50 resampled price/equity paths.
   */
  fun runMonteCarlo(
    backtestResult: BacktestResult,
    numPaths: Int = 50,
    steps: Int = 60
  ): MonteCarloResult {
    val paths = mutableListOf<List<Double>>()
    val baseEquity = backtestResult.initialCapital
    val drift = (backtestResult.totalReturnPct / 100.0) / steps
    val vol = (backtestResult.maxDrawdownPct / 100.0) / sqrt(steps.toDouble()) * 0.8 + 0.015

    var profitablePaths = 0
    val finalReturns = mutableListOf<Double>()
    var maxPathDd = 0.0

    for (p in 0 until numPaths) {
      val curve = mutableListOf<Double>()
      var current = baseEquity
      curve.add(current)
      var peak = current

      for (s in 1..steps) {
        val shock = random.nextGaussian() * vol + drift
        current = max(100.0, current * (1.0 + shock))
        curve.add(current)
        peak = max(peak, current)
        val dd = ((peak - current) / peak) * 100.0
        maxPathDd = max(maxPathDd, dd)
      }

      val ret = ((current - baseEquity) / baseEquity) * 100.0
      finalReturns.add(ret)
      if (ret > 0) profitablePaths++
      paths.add(curve)
    }

    finalReturns.sort()
    // 5% worst quantile for 95% VaR
    val var95Index = (numPaths * 0.05).toInt()
    val var95 = -finalReturns[var95Index]

    return MonteCarloResult(
      simulatedPaths = paths,
      var95Pct = max(0.0, var95),
      expectedReturnPct = finalReturns.average(),
      worstCaseDrawdownPct = maxPathDd,
      probabilityOfProfitPct = (profitablePaths.toDouble() / numPaths) * 100.0
    )
  }

  private fun createScenario(
    id: String,
    name: String,
    description: String,
    defaultSymbol: String,
    basePrice: Double,
    trendSlope: Double,
    volatility: Double,
    bars: Int,
    hasCrash: Boolean = false,
    isOscillating: Boolean = false
  ): Scenario {
    val rand = Random(id.hashCode().toLong())
    val list = mutableListOf<Candle>()
    var current = basePrice
    var time = System.currentTimeMillis() - (bars * 3600000L)

    for (i in 0 until bars) {
      var drift = trendSlope
      if (hasCrash && i in (bars * 0.45).toInt()..(bars * 0.55).toInt()) {
        drift = -0.045 // Flash crash drop
      } else if (isOscillating) {
        drift = kotlin.math.sin(i / 8.0) * 0.015
      }

      val shock = rand.nextGaussian() * volatility + drift
      val open = current
      val close = open * (1.0 + shock)
      val high = max(open, close) * (1.0 + rand.nextDouble() * volatility * 0.3)
      val low = min(open, close) * (1.0 - rand.nextDouble() * volatility * 0.3)
      val volume = 500000.0 + rand.nextDouble() * 2500000.0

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
      time += 3600000L
    }

    return Scenario(
      id = id,
      name = name,
      description = description,
      defaultSymbol = defaultSymbol,
      candles = list
    )
  }
}
