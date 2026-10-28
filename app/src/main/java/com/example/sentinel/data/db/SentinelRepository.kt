package com.example.sentinel.data.db

import com.example.sentinel.domain.model.Strategy
import com.example.sentinel.domain.model.TradeLog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SentinelRepository(private val database: SentinelDatabase) {
  val allStrategies: Flow<List<Strategy>> = database.strategyDao().getAllStrategies().map { list ->
    list.map { it.toDomain() }
  }

  val allTrades: Flow<List<TradeLog>> = database.tradeLogDao().getAllTrades().map { list ->
    list.map { it.toDomain() }
  }

  val allBacktests: Flow<List<BacktestEntity>> = database.backtestDao().getAllBacktests()

  suspend fun insertStrategy(strategy: Strategy) {
    database.strategyDao().insertStrategy(StrategyEntity.fromDomain(strategy))
  }

  suspend fun updateStrategy(strategy: Strategy) {
    database.strategyDao().updateStrategy(StrategyEntity.fromDomain(strategy))
  }

  suspend fun deleteStrategy(id: String) {
    database.strategyDao().deleteStrategyById(id)
  }

  suspend fun insertTradeLog(trade: TradeLog) {
    database.tradeLogDao().insertTrade(TradeLogEntity.fromDomain(trade))
  }

  suspend fun clearTrades() {
    database.tradeLogDao().clearAllTrades()
  }

  suspend fun insertBacktest(backtest: BacktestEntity) {
    database.backtestDao().insertBacktest(backtest)
  }

  suspend fun clearBacktests() {
    database.backtestDao().clearAllBacktests()
  }

  suspend fun seedDefaultsIfEmpty() {
    val existing = database.strategyDao().getStrategyById(SentinelDatabase.defaultStrategies[0].id)
    if (existing == null) {
      database.strategyDao().insertAllStrategies(SentinelDatabase.defaultStrategies)
    }
  }
}
