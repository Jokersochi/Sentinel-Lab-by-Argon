package com.example.sentinel.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.sentinel.domain.model.OrderSide
import com.example.sentinel.domain.model.Strategy
import com.example.sentinel.domain.model.StrategyType
import com.example.sentinel.domain.model.TradeLog

@Entity(tableName = "strategies")
data class StrategyEntity(
  @PrimaryKey val id: String,
  val name: String,
  val description: String,
  val type: String,
  val active: Boolean,
  val symbol: String,
  val fastPeriod: Int,
  val slowPeriod: Int,
  val rsiThreshold: Int,
  val stopLossPct: Double,
  val takeProfitPct: Double,
  val leverage: Int,
  val positionSizePct: Double,
  val lastSignal: String,
  val totalExecutions: Int,
  val winCount: Int,
  val realizedPnl: Double
) {
  fun toDomain(): Strategy {
    return Strategy(
      id = id,
      name = name,
      description = description,
      type = try { StrategyType.valueOf(type) } catch (_: Exception) { StrategyType.MOMENTUM_TREND },
      active = active,
      symbol = symbol,
      fastPeriod = fastPeriod,
      slowPeriod = slowPeriod,
      rsiThreshold = rsiThreshold,
      stopLossPct = stopLossPct,
      takeProfitPct = takeProfitPct,
      leverage = leverage,
      positionSizePct = positionSizePct,
      lastSignal = lastSignal,
      totalExecutions = totalExecutions,
      winCount = winCount,
      realizedPnl = realizedPnl
    )
  }

  companion object {
    fun fromDomain(strategy: Strategy): StrategyEntity {
      return StrategyEntity(
        id = strategy.id,
        name = strategy.name,
        description = strategy.description,
        type = strategy.type.name,
        active = strategy.active,
        symbol = strategy.symbol,
        fastPeriod = strategy.fastPeriod,
        slowPeriod = strategy.slowPeriod,
        rsiThreshold = strategy.rsiThreshold,
        stopLossPct = strategy.stopLossPct,
        takeProfitPct = strategy.takeProfitPct,
        leverage = strategy.leverage,
        positionSizePct = strategy.positionSizePct,
        lastSignal = strategy.lastSignal,
        totalExecutions = strategy.totalExecutions,
        winCount = strategy.winCount,
        realizedPnl = strategy.realizedPnl
      )
    }
  }
}

@Entity(tableName = "trade_logs")
data class TradeLogEntity(
  @PrimaryKey val id: String,
  val symbol: String,
  val side: String,
  val entryPrice: Double,
  val exitPrice: Double,
  val quantity: Double,
  val pnl: Double,
  val pnlPercent: Double,
  val fee: Double,
  val reason: String,
  val timestamp: Long
) {
  fun toDomain(): TradeLog {
    return TradeLog(
      id = id,
      symbol = symbol,
      side = try { OrderSide.valueOf(side) } catch (_: Exception) { OrderSide.BUY },
      entryPrice = entryPrice,
      exitPrice = exitPrice,
      quantity = quantity,
      pnl = pnl,
      pnlPercent = pnlPercent,
      fee = fee,
      reason = reason,
      timestamp = timestamp
    )
  }

  companion object {
    fun fromDomain(log: TradeLog): TradeLogEntity {
      return TradeLogEntity(
        id = log.id,
        symbol = log.symbol,
        side = log.side.name,
        entryPrice = log.entryPrice,
        exitPrice = log.exitPrice,
        quantity = log.quantity,
        pnl = log.pnl,
        pnlPercent = log.pnlPercent,
        fee = log.fee,
        reason = log.reason,
        timestamp = log.timestamp
      )
    }
  }
}

@Entity(tableName = "saved_backtests")
data class BacktestEntity(
  @PrimaryKey val id: String,
  val strategyName: String,
  val symbol: String,
  val scenarioName: String,
  val initialCapital: Double,
  val finalCapital: Double,
  val totalReturnPct: Double,
  val sharpeRatio: Double,
  val maxDrawdownPct: Double,
  val winRatePct: Double,
  val totalTrades: Int,
  val equityPointsCsv: String,
  val timestamp: Long
)
