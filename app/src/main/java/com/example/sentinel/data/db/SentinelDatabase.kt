package com.example.sentinel.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
  entities = [StrategyEntity::class, TradeLogEntity::class, BacktestEntity::class],
  version = 1,
  exportSchema = false
)
abstract class SentinelDatabase : RoomDatabase() {
  abstract fun strategyDao(): StrategyDao
  abstract fun tradeLogDao(): TradeLogDao
  abstract fun backtestDao(): BacktestDao

  companion object {
    @Volatile
    private var INSTANCE: SentinelDatabase? = null

    fun getDatabase(context: Context): SentinelDatabase {
      return INSTANCE ?: synchronized(this) {
        val instance = Room.databaseBuilder(
          context.applicationContext,
          SentinelDatabase::class.java,
          "sentinel_lab.db"
        )
          .addCallback(object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
              super.onCreate(db)
              CoroutineScope(Dispatchers.IO).launch {
                getDatabase(context).strategyDao().insertAllStrategies(defaultStrategies)
              }
            }
          })
          .fallbackToDestructiveMigration()
          .build()
        INSTANCE = instance
        instance
      }
    }

    val defaultStrategies = listOf(
      StrategyEntity(
        id = "strat_momentum_btc",
        name = "Alpha Trend (EMA Cross)",
        description = "Dual Exponential Moving Average crossover with ATR volatility trailing stop.",
        type = "MOMENTUM_TREND",
        active = true,
        symbol = "BTC/USDT",
        fastPeriod = 9,
        slowPeriod = 21,
        rsiThreshold = 45,
        stopLossPct = 2.0,
        takeProfitPct = 6.0,
        leverage = 3,
        positionSizePct = 12.0,
        lastSignal = "BUY",
        totalExecutions = 28,
        winCount = 18,
        realizedPnl = 4250.0
      ),
      StrategyEntity(
        id = "strat_mean_rev_eth",
        name = "Bollinger Mean Reversion",
        description = "Captures statistical oversold/overbought price extremes on Bollinger Bands with RSI confirmation.",
        type = "MEAN_REVERSION",
        active = true,
        symbol = "ETH/USDT",
        fastPeriod = 20,
        slowPeriod = 2,
        rsiThreshold = 30,
        stopLossPct = 1.8,
        takeProfitPct = 4.2,
        leverage = 5,
        positionSizePct = 15.0,
        lastSignal = "HOLD",
        totalExecutions = 41,
        winCount = 27,
        realizedPnl = 3120.0
      ),
      StrategyEntity(
        id = "strat_grid_sol",
        name = "Dynamic Grid Matrix",
        description = "Places geometric limit grid layers catching intraday volatility in trading ranges.",
        type = "GRID_TRADING",
        active = false,
        symbol = "SOL/USDT",
        fastPeriod = 10,
        slowPeriod = 30,
        rsiThreshold = 50,
        stopLossPct = 3.5,
        takeProfitPct = 2.5,
        leverage = 2,
        positionSizePct = 8.0,
        lastSignal = "NEUTRAL",
        totalExecutions = 84,
        winCount = 59,
        realizedPnl = 1940.0
      ),
      StrategyEntity(
        id = "strat_breakout_nvda",
        name = "Donchian Squeeze Breakout",
        description = "Detects low-volatility compression followed by volume expansion momentum breakout.",
        type = "VOLATILITY_BREAKOUT",
        active = true,
        symbol = "NVDA",
        fastPeriod = 20,
        slowPeriod = 50,
        rsiThreshold = 60,
        stopLossPct = 2.5,
        takeProfitPct = 8.0,
        leverage = 2,
        positionSizePct = 10.0,
        lastSignal = "BUY",
        totalExecutions = 19,
        winCount = 13,
        realizedPnl = 5480.0
      ),
      StrategyEntity(
        id = "strat_stat_arb",
        name = "Pairs Arbitrage (BTC vs ETH)",
        description = "Synthetic cointegration spread tracking entering mean-reverting positions on 2-sigma divergences.",
        type = "STAT_ARBITRAGE",
        active = false,
        symbol = "ETH/USDT",
        fastPeriod = 14,
        slowPeriod = 40,
        rsiThreshold = 35,
        stopLossPct = 1.5,
        takeProfitPct = 3.0,
        leverage = 4,
        positionSizePct = 15.0,
        lastSignal = "HOLD",
        totalExecutions = 33,
        winCount = 22,
        realizedPnl = 2390.0
      )
    )
  }
}
