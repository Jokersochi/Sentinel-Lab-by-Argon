package com.example.sentinel.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StrategyDao {
  @Query("SELECT * FROM strategies ORDER BY name ASC")
  fun getAllStrategies(): Flow<List<StrategyEntity>>

  @Query("SELECT * FROM strategies WHERE id = :id")
  suspend fun getStrategyById(id: String): StrategyEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertStrategy(strategy: StrategyEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAllStrategies(strategies: List<StrategyEntity>)

  @Update
  suspend fun updateStrategy(strategy: StrategyEntity)

  @Query("DELETE FROM strategies WHERE id = :id")
  suspend fun deleteStrategyById(id: String)
}

@Dao
interface TradeLogDao {
  @Query("SELECT * FROM trade_logs ORDER BY timestamp DESC")
  fun getAllTrades(): Flow<List<TradeLogEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTrade(trade: TradeLogEntity)

  @Query("DELETE FROM trade_logs")
  suspend fun clearAllTrades()
}

@Dao
interface BacktestDao {
  @Query("SELECT * FROM saved_backtests ORDER BY timestamp DESC")
  fun getAllBacktests(): Flow<List<BacktestEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBacktest(backtest: BacktestEntity)

  @Query("DELETE FROM saved_backtests")
  suspend fun clearAllBacktests()
}
