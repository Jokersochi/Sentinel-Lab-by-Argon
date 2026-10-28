package com.example.sentinel.domain.model

enum class AssetCategory {
  CRYPTO,
  EQUITY,
  COMMODITY,
  FOREX
}

enum class OrderSide {
  BUY,
  SELL
}

enum class OrderType {
  MARKET,
  LIMIT,
  STOP_LOSS
}

enum class OrderStatus {
  PENDING,
  FILLED,
  CANCELED
}

enum class StrategyType {
  MOMENTUM_TREND,
  MEAN_REVERSION,
  GRID_TRADING,
  VOLATILITY_BREAKOUT,
  STAT_ARBITRAGE
}

enum class MarketRegimeType(val title: String) {
  BULL_TREND("Strong Bullish Trend"),
  BEAR_TREND("Bearish Downtrend"),
  CHOPPY_RANGE("Mean-Reverting Range"),
  VOLATILE_EXPANSION("High Volatility Squeeze")
}

data class Candle(
  val timestamp: Long,
  val open: Double,
  val high: Double,
  val low: Double,
  val close: Double,
  val volume: Double
)

data class OrderBookLevel(
  val price: Double,
  val size: Double,
  val total: Double
)

data class OrderBook(
  val symbol: String,
  val bids: List<OrderBookLevel>,
  val asks: List<OrderBookLevel>,
  val spread: Double,
  val imbalanceRatio: Double // > 0.5 means bid heavy
)

data class MarketTicker(
  val symbol: String,
  val name: String,
  val category: AssetCategory,
  val price: Double,
  val change24h: Double,
  val changePercent24h: Double,
  val high24h: Double,
  val low24h: Double,
  val volume24h: Double,
  val candles: List<Candle> = emptyList()
)

data class Order(
  val id: String,
  val symbol: String,
  val side: OrderSide,
  val type: OrderType,
  val price: Double,
  val quantity: Double,
  val leverage: Int = 1,
  val status: OrderStatus = OrderStatus.PENDING,
  val timestamp: Long = System.currentTimeMillis(),
  val executedPrice: Double = 0.0,
  val fee: Double = 0.0
)

data class Position(
  val id: String,
  val symbol: String,
  val side: OrderSide,
  val entryPrice: Double,
  val currentPrice: Double,
  val quantity: Double,
  val leverage: Int,
  val timestamp: Long = System.currentTimeMillis()
) {
  val positionValue: Double get() = quantity * currentPrice
  val initialMargin: Double get() = (quantity * entryPrice) / leverage
  val unrealizedPnl: Double
    get() = if (side == OrderSide.BUY) {
      (currentPrice - entryPrice) * quantity
    } else {
      (entryPrice - currentPrice) * quantity
    }
  val unrealizedPnlPercent: Double
    get() = if (initialMargin > 0.0) (unrealizedPnl / initialMargin) * 100.0 else 0.0
  val liquidationPrice: Double
    get() = if (side == OrderSide.BUY) {
      entryPrice * (1.0 - (0.9 / leverage))
    } else {
      entryPrice * (1.0 + (0.9 / leverage))
    }
}

data class PortfolioAccount(
  val cashBalance: Double = 100000.0,
  val initialDeposit: Double = 100000.0,
  val realizedPnl: Double = 0.0,
  val totalFeesPaid: Double = 0.0,
  val usedMargin: Double = 0.0,
  val unrealizedPnl: Double = 0.0
) {
  val totalEquity: Double get() = cashBalance + unrealizedPnl
  val availableMargin: Double get() = (totalEquity - usedMargin).coerceAtLeast(0.0)
  val marginLevelPercent: Double
    get() = if (usedMargin > 0.0) (totalEquity / usedMargin) * 100.0 else 999.0
  val totalReturnPercent: Double
    get() = if (initialDeposit > 0.0) ((totalEquity - initialDeposit) / initialDeposit) * 100.0 else 0.0
}

data class Strategy(
  val id: String,
  val name: String,
  val description: String,
  val type: StrategyType,
  val active: Boolean = false,
  val symbol: String = "BTC/USDT",
  val fastPeriod: Int = 12,
  val slowPeriod: Int = 26,
  val rsiThreshold: Int = 30,
  val stopLossPct: Double = 2.5,
  val takeProfitPct: Double = 5.0,
  val leverage: Int = 3,
  val positionSizePct: Double = 10.0,
  val lastSignal: String = "HOLD",
  val totalExecutions: Int = 0,
  val winCount: Int = 0,
  val realizedPnl: Double = 0.0
)

data class TradeLog(
  val id: String,
  val symbol: String,
  val side: OrderSide,
  val entryPrice: Double,
  val exitPrice: Double,
  val quantity: Double,
  val pnl: Double,
  val pnlPercent: Double,
  val fee: Double,
  val reason: String,
  val timestamp: Long = System.currentTimeMillis()
)

data class BacktestResult(
  val id: String,
  val strategyName: String,
  val symbol: String,
  val scenarioName: String,
  val initialCapital: Double,
  val finalCapital: Double,
  val totalReturnPct: Double,
  val cagrPct: Double,
  val sharpeRatio: Double,
  val sortinoRatio: Double,
  val maxDrawdownPct: Double,
  val winRatePct: Double,
  val profitFactor: Double,
  val totalTrades: Int,
  val winningTrades: Int,
  val losingTrades: Int,
  val equityCurve: List<Double>,
  val timestamp: Long = System.currentTimeMillis()
)

data class MarketRegime(
  val symbol: String,
  val type: MarketRegimeType,
  val confidencePct: Int,
  val volatilityAnnualized: Double,
  val adxTrendStrength: Double,
  val rsi: Double,
  val macdSignal: String,
  val orderFlowBias: String
)

enum class DataSourceMode(val displayName: String) {
  LIVE_API("Live Binance API"),
  SIMULATION("Internal Simulation")
}

data class ApiStatus(
  val mode: DataSourceMode = DataSourceMode.SIMULATION,
  val isOnline: Boolean = true,
  val latencyMs: Long = 0L,
  val lastUpdated: Long = System.currentTimeMillis(),
  val message: String = "Ready"
)

data class MarketIndicators(
  val symbol: String,
  val timestamp: Long = System.currentTimeMillis(),
  val interval: String = "1h",
  val candleCount: Int = 60,
  val currentPrice: Double,
  val rsi14: Double,
  val ema9: Double,
  val ema21: Double,
  val ema50: Double,
  val macdLine: Double,
  val macdSignal: Double,
  val macdHistogram: Double,
  val bollingerUpper: Double,
  val bollingerMiddle: Double,
  val bollingerLower: Double,
  val bollingerBandwidthPct: Double,
  val bollingerPercentB: Double = 0.5,
  val atr14: Double,
  val volatilityAnnualizedPct: Double,
  val vwap: Double,
  val pivotPoint: Double,
  val resistance1: Double,
  val support1: Double,
  val consensusSignal: String,
  val consensusScore: Int,
  val trendSignal: String = "NEUTRAL",
  val oscillatorSignal: String = "NEUTRAL",
  val volumeSignal: String = "NEUTRAL",
  val rsiHistory: List<Double> = emptyList(),
  val macdHistogramHistory: List<Double> = emptyList(),
  val ema9History: List<Double> = emptyList(),
  val ema21History: List<Double> = emptyList(),
  val bollingerUpperHistory: List<Double> = emptyList(),
  val bollingerLowerHistory: List<Double> = emptyList()
)


