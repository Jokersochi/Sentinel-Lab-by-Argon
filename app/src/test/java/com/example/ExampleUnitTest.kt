package com.example

import com.example.sentinel.domain.engine.BacktestingEngine
import com.example.sentinel.domain.engine.ExecutionEngine
import com.example.sentinel.domain.engine.MarketSimulationEngine
import com.example.sentinel.domain.engine.QuantStrategyRunner
import com.example.sentinel.domain.model.OrderSide
import com.example.sentinel.domain.model.OrderType
import com.example.sentinel.domain.model.Strategy
import com.example.sentinel.domain.model.StrategyType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun testSentinelAccountingInvariants() {
    val executionEngine = ExecutionEngine(initialDeposit = 100000.0)
    val (validInitial, msgInitial) = executionEngine.auditInvariants()
    assertTrue(msgInitial, validInitial)

    // Submit a market order
    val (placed, orderMsg) = executionEngine.submitOrder(
      symbol = "BTC/USDT",
      side = OrderSide.BUY,
      type = OrderType.MARKET,
      price = 68000.0,
      quantity = 1.0,
      leverage = 5
    )
    assertTrue(orderMsg, placed)
    assertEquals(1, executionEngine.positions.size)

    val (validAfterOrder, msgAfterOrder) = executionEngine.auditInvariants()
    assertTrue(msgAfterOrder, validAfterOrder)

    // Close position
    val pos = executionEngine.positions.first()
    val closed = executionEngine.closePosition(pos.id, 70000.0, "UNIT_TEST_TP")
    assertNotNull(closed)
    assertTrue(closed!!.pnl > 0)

    val (validAfterClose, msgAfterClose) = executionEngine.auditInvariants()
    assertTrue(msgAfterClose, validAfterClose)
  }

  @Test
  fun testBacktestingEngineExecution() {
    val engine = BacktestingEngine()
    val scenario = engine.scenarios.first()
    val strategy = Strategy(
      id = "test_strat",
      name = "Test Trend",
      description = "Momentum test",
      type = StrategyType.MOMENTUM_TREND,
      active = true,
      symbol = "BTC/USDT",
      fastPeriod = 5,
      slowPeriod = 15,
      rsiThreshold = 30,
      stopLossPct = 2.0,
      takeProfitPct = 5.0,
      leverage = 3,
      positionSizePct = 10.0
    )

    val result = engine.runBacktest(strategy, scenario, 100000.0)
    assertTrue(result.equityCurve.isNotEmpty())
    assertTrue(result.maxDrawdownPct >= 0.0)

    val mc = engine.runMonteCarlo(result, numPaths = 10, steps = 20)
    assertEquals(10, mc.simulatedPaths.size)
  }

  @Test
  fun testMarketSimulationTicks() {
    val engine = MarketSimulationEngine()
    val initial = engine.getAllTickers()
    assertTrue(initial.isNotEmpty())

    val updated = engine.nextTick()
    assertEquals(initial.size, updated.size)

    val book = engine.generateOrderBook("BTC/USDT")
    assertTrue(book.bids.isNotEmpty())
    assertTrue(book.asks.isNotEmpty())
    assertTrue(book.spread >= 0)
  }

  @Test
  fun testRetrofitClientConfiguration() {
    val service = com.example.sentinel.data.remote.api.RetrofitClient.apiService
    assertNotNull(service)
    assertEquals("https://data-api.binance.vision/", com.example.sentinel.data.remote.api.RetrofitClient.retrofit.baseUrl().toString())
  }

  @Test
  fun testKlineAdapterDeserialization() {
    val json = """
      [1499040000000,"65000.00","66000.00","64500.00","65500.00","1250.5",1499043600000,"81907750.0",1500,"600.0","39300000.0","0"]
    """.trimIndent()
    val moshi = com.example.sentinel.data.remote.api.RetrofitClient.moshi
    val adapter = moshi.adapter(com.example.sentinel.domain.model.Candle::class.java)
    val candle = adapter.fromJson(json)

    assertNotNull(candle)
    assertEquals(1499040000000L, candle!!.timestamp)
    assertEquals(65000.0, candle.open, 0.001)
    assertEquals(66000.0, candle.high, 0.001)
    assertEquals(64500.0, candle.low, 0.001)
    assertEquals(65500.0, candle.close, 0.001)
    assertEquals(1250.5, candle.volume, 0.001)
  }

  @Test
  fun testMarketDataServiceIndicatorComputation() {
    val service = com.example.sentinel.domain.service.BinanceMarketDataService()
    val candles = com.example.sentinel.domain.engine.MarketSimulationEngine.generateInitialCandles(68000.0, 0.015, 60)
    assertTrue(candles.size >= 50)

    val indicators = service.computeMarketIndicators("BTC/USDT", 68500.0, candles, interval = "4h")
    assertEquals("BTC/USDT", indicators.symbol)
    assertEquals("4h", indicators.interval)
    assertEquals(60, indicators.candleCount)
    assertEquals(68500.0, indicators.currentPrice, 0.001)
    assertTrue("RSI should be between 0 and 100", indicators.rsi14 in 0.0..100.0)
    assertTrue("Bollinger upper should be >= middle", indicators.bollingerUpper >= indicators.bollingerMiddle)
    assertTrue("Bollinger middle should be >= lower", indicators.bollingerMiddle >= indicators.bollingerLower)
    assertTrue("Bollinger %B should be in 0..1", indicators.bollingerPercentB in 0.0..1.0)
    assertTrue("ATR should be positive", indicators.atr14 > 0.0)
    assertTrue("VWAP should be positive", indicators.vwap > 0.0)
    assertTrue("Pivot Point should be positive", indicators.pivotPoint > 0.0)
    assertTrue("Resistance1 should be >= Support1", indicators.resistance1 >= indicators.support1)
    assertNotNull(indicators.consensusSignal)
    assertEquals(40, indicators.rsiHistory.size)
    assertEquals(40, indicators.macdHistogramHistory.size)
    assertEquals(40, indicators.ema9History.size)
    assertEquals(40, indicators.ema21History.size)
    assertEquals(40, indicators.bollingerUpperHistory.size)
    assertEquals(40, indicators.bollingerLowerHistory.size)
  }
}

