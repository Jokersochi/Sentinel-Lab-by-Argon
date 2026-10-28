package com.example.sentinel.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.sentinel.data.db.SentinelDatabase
import com.example.sentinel.data.db.SentinelRepository
import com.example.sentinel.domain.engine.BacktestingEngine
import com.example.sentinel.domain.engine.ExecutionEngine
import com.example.sentinel.domain.engine.MarketSimulationEngine
import com.example.sentinel.domain.engine.MonteCarloResult
import com.example.sentinel.domain.engine.QuantStrategyRunner
import com.example.sentinel.domain.model.ApiStatus
import com.example.sentinel.domain.model.BacktestResult
import com.example.sentinel.domain.model.Candle
import com.example.sentinel.domain.model.DataSourceMode
import com.example.sentinel.domain.model.MarketIndicators
import com.example.sentinel.domain.model.MarketRegime
import com.example.sentinel.domain.model.MarketTicker
import com.example.sentinel.domain.model.Order
import com.example.sentinel.domain.model.OrderSide
import com.example.sentinel.domain.model.OrderType
import com.example.sentinel.domain.model.PortfolioAccount
import com.example.sentinel.domain.model.Position
import com.example.sentinel.domain.model.Strategy
import com.example.sentinel.domain.model.TradeLog
import com.example.sentinel.domain.service.BinanceMarketDataService
import com.example.sentinel.domain.service.MarketDataService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class SentinelViewModel @JvmOverloads constructor(
  application: Application,
  val marketDataService: MarketDataService = BinanceMarketDataService()
) : AndroidViewModel(application) {

  private val database = SentinelDatabase.getDatabase(application)
  val repository = SentinelRepository(database)

  val marketEngine = MarketSimulationEngine()
  val executionEngine = ExecutionEngine(initialDeposit = 100000.0)
  val strategyRunner = QuantStrategyRunner(executionEngine)
  val backtestingEngine = BacktestingEngine()

  private val _selectedTab = MutableStateFlow(0)
  val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

  private val _language = MutableStateFlow(AppLanguage.RU)
  val language: StateFlow<AppLanguage> = _language.asStateFlow()

  private val _selectedSymbol = MutableStateFlow("BTC/USDT")
  val selectedSymbol: StateFlow<String> = _selectedSymbol.asStateFlow()

  private val _selectedInterval = MutableStateFlow("1h")
  val selectedInterval: StateFlow<String> = _selectedInterval.asStateFlow()

  private val _marketTickers = MutableStateFlow(marketEngine.getAllTickers())
  val marketTickers: StateFlow<List<MarketTicker>> = _marketTickers.asStateFlow()

  private val _orderBook = MutableStateFlow(marketEngine.generateOrderBook("BTC/USDT"))
  val orderBook = _orderBook.asStateFlow()

  private val _marketRegime = MutableStateFlow(marketEngine.detectMarketRegime("BTC/USDT"))
  val marketRegime: StateFlow<MarketRegime> = _marketRegime.asStateFlow()

  // Live Data & Indicators States
  private val _dataSourceMode = MutableStateFlow(DataSourceMode.LIVE_API)
  val dataSourceMode: StateFlow<DataSourceMode> = _dataSourceMode.asStateFlow()

  private val _apiStatus = MutableStateFlow(ApiStatus(mode = DataSourceMode.LIVE_API, isOnline = true, message = "Инициализация Live API..."))
  val apiStatus: StateFlow<ApiStatus> = _apiStatus.asStateFlow()

  private val _marketIndicators = MutableStateFlow<MarketIndicators?>(null)
  val marketIndicators: StateFlow<MarketIndicators?> = _marketIndicators.asStateFlow()

  private val _multiAssetIndicators = MutableStateFlow<Map<String, MarketIndicators>>(emptyMap())
  val multiAssetIndicators: StateFlow<Map<String, MarketIndicators>> = _multiAssetIndicators.asStateFlow()

  private val _isRefreshingLive = MutableStateFlow(false)
  val isRefreshingLive: StateFlow<Boolean> = _isRefreshingLive.asStateFlow()

  val strategies: StateFlow<List<Strategy>> = repository.allStrategies
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val _positions = MutableStateFlow(executionEngine.positions)
  val positions: StateFlow<List<Position>> = _positions.asStateFlow()

  private val _activeOrders = MutableStateFlow(executionEngine.activeOrders)
  val activeOrders: StateFlow<List<Order>> = _activeOrders.asStateFlow()

  val dbTrades: StateFlow<List<TradeLog>> = repository.allTrades
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val _portfolio = MutableStateFlow(executionEngine.account)
  val portfolio: StateFlow<PortfolioAccount> = _portfolio.asStateFlow()

  private val _invariantStatus = MutableStateFlow(executionEngine.auditInvariants())
  val invariantStatus: StateFlow<Pair<Boolean, String>> = _invariantStatus.asStateFlow()

  // Backtest & Monte Carlo states
  val backtestScenarios = backtestingEngine.scenarios

  private val _selectedScenarioId = MutableStateFlow(backtestScenarios.first().id)
  val selectedScenarioId: StateFlow<String> = _selectedScenarioId.asStateFlow()

  private val _currentBacktest = MutableStateFlow<BacktestResult?>(null)
  val currentBacktest: StateFlow<BacktestResult?> = _currentBacktest.asStateFlow()

  private val _currentMonteCarlo = MutableStateFlow<MonteCarloResult?>(null)
  val currentMonteCarlo: StateFlow<MonteCarloResult?> = _currentMonteCarlo.asStateFlow()

  private val _isBacktesting = MutableStateFlow(false)
  val isBacktesting: StateFlow<Boolean> = _isBacktesting.asStateFlow()

  private val _userFeedback = MutableStateFlow<String?>(null)
  val userFeedback: StateFlow<String?> = _userFeedback.asStateFlow()

  init {
    recalculateSimulationIndicators()
    viewModelScope.launch(Dispatchers.IO) {
      repository.seedDefaultsIfEmpty()
    }
    // Fetch initial live data
    refreshLiveData()
    startMarketLoop()
  }

  fun setTab(index: Int) {
    _selectedTab.value = index
  }

  fun toggleLanguage() {
    val next = if (_language.value == AppLanguage.RU) AppLanguage.EN else AppLanguage.RU
    _language.value = next
    _userFeedback.value = if (next == AppLanguage.RU) "Язык интерфейса: Русский (RU)" else "Interface language: English (EN)"
  }

  fun setLanguage(lang: AppLanguage) {
    _language.value = lang
  }

  fun setDataSourceMode(mode: DataSourceMode) {
    _dataSourceMode.value = mode
    val isRu = _language.value == AppLanguage.RU
    _apiStatus.value = _apiStatus.value.copy(
      mode = mode,
      message = if (mode == DataSourceMode.LIVE_API) {
        if (isRu) "Переключено на Live Binance API" else "Switched to Live Binance API"
      } else {
        if (isRu) "Переключено на внутреннюю симуляцию" else "Switched to Simulation Engine"
      }
    )
    if (mode == DataSourceMode.LIVE_API) {
      refreshLiveData()
    } else {
      recalculateSimulationIndicators()
    }
  }

  fun selectSymbol(symbol: String) {
    _selectedSymbol.value = symbol
    if (_dataSourceMode.value == DataSourceMode.LIVE_API) {
      refreshLiveData()
    } else {
      _orderBook.value = marketEngine.generateOrderBook(symbol)
      _marketRegime.value = marketEngine.detectMarketRegime(symbol)
      recalculateSimulationIndicators()
    }
  }

  fun selectInterval(interval: String) {
    val normalized = interval.lowercase()
    _selectedInterval.value = normalized
    if (_dataSourceMode.value == DataSourceMode.LIVE_API) {
      refreshLiveData()
    } else {
      recalculateSimulationIndicators()
    }
  }

  fun selectScenario(scenarioId: String) {
    _selectedScenarioId.value = scenarioId
  }

  fun clearFeedback() {
    _userFeedback.value = null
  }

  /**
   * Fetches real-time market data, L2 order book, historical klines,
   * and calculates technical market indicators via Retrofit.
   */
  fun refreshLiveData() {
    viewModelScope.launch(Dispatchers.IO) {
      _isRefreshingLive.value = true
      val sym = _selectedSymbol.value
      val interval = _selectedInterval.value
      val start = System.currentTimeMillis()

      try {
        // 1. Fetch live ticker
        val tickerResult = marketDataService.fetchLiveTicker(sym)
        // 2. Fetch live order book
        val bookResult = marketDataService.fetchOrderBook(sym, limit = 10)
        // 3. Fetch historical klines for selected interval
        val candlesResult = marketDataService.fetchHistoricalCandles(sym, interval = interval, limit = 60)

        val latency = System.currentTimeMillis() - start

        if (tickerResult.isSuccess && bookResult.isSuccess) {
          val liveTicker = tickerResult.getOrThrow()
          val liveBook = bookResult.getOrThrow()
          val liveCandles = candlesResult.getOrDefault(emptyList())

          val fullTicker = if (liveCandles.isNotEmpty()) {
            liveTicker.copy(candles = liveCandles)
          } else {
            val existing = _marketTickers.value.firstOrNull { it.symbol == sym }
            liveTicker.copy(candles = existing?.candles ?: emptyList())
          }

          // Update active ticker in list
          _marketTickers.value = _marketTickers.value.map {
            if (it.symbol == sym) fullTicker else it
          }
          _orderBook.value = liveBook

          // Compute technical indicators from real candles
          val indicators = marketDataService.computeMarketIndicators(
            symbol = sym,
            currentPrice = liveTicker.price,
            candles = fullTicker.candles,
            interval = interval
          )
          _marketIndicators.value = indicators

          _apiStatus.value = ApiStatus(
            mode = DataSourceMode.LIVE_API,
            isOnline = true,
            latencyMs = latency,
            lastUpdated = System.currentTimeMillis(),
            message = "Binance API Online (${latency}ms)"
          )

          // Also attempt to refresh all crypto tickers in background
          val cryptoSymbols = _marketTickers.value
            .filter { it.symbol.contains("USDT") || it.symbol.contains("BTC") }
            .map { it.symbol }
          val allLive = marketDataService.fetchAllLiveTickers(cryptoSymbols).getOrNull()
          if (!allLive.isNullOrEmpty()) {
            val liveMap = allLive.associateBy { it.symbol }
            _marketTickers.value = _marketTickers.value.map { current ->
              val update = liveMap[current.symbol]
              if (update != null) {
                current.copy(
                  price = update.price,
                  change24h = update.change24h,
                  changePercent24h = update.changePercent24h,
                  high24h = update.high24h,
                  low24h = update.low24h,
                  volume24h = update.volume24h
                )
              } else current
            }
          }
          updateMultiAssetIndicators()
        } else {
          val errorMsg = tickerResult.exceptionOrNull()?.message ?: "Network error"
          _apiStatus.value = ApiStatus(
            mode = DataSourceMode.LIVE_API,
            isOnline = false,
            latencyMs = latency,
            lastUpdated = System.currentTimeMillis(),
            message = "API Warning: $errorMsg (Serving cache)"
          )
          recalculateSimulationIndicators()
        }
      } catch (e: Exception) {
        val latency = System.currentTimeMillis() - start
        _apiStatus.value = ApiStatus(
          mode = DataSourceMode.LIVE_API,
          isOnline = false,
          latencyMs = latency,
          lastUpdated = System.currentTimeMillis(),
          message = "Network unreachable (${e.localizedMessage ?: "timeout"})"
        )
        recalculateSimulationIndicators()
      } finally {
        _isRefreshingLive.value = false
      }
    }
  }

  private fun recalculateSimulationIndicators() {
    val sym = _selectedSymbol.value
    val interval = _selectedInterval.value
    val ticker = _marketTickers.value.firstOrNull { it.symbol == sym } ?: return
    val indicators = marketDataService.computeMarketIndicators(
      symbol = sym,
      currentPrice = ticker.price,
      candles = ticker.candles,
      interval = interval
    )
    _marketIndicators.value = indicators
    updateMultiAssetIndicators()
  }

  private fun updateMultiAssetIndicators() {
    val interval = _selectedInterval.value
    val currentActiveSym = _selectedSymbol.value
    val currentActiveInd = _marketIndicators.value
    val map = mutableMapOf<String, MarketIndicators>()
    _marketTickers.value.forEach { t ->
      if (t.symbol == currentActiveSym && currentActiveInd != null) {
        map[t.symbol] = currentActiveInd
      } else {
        map[t.symbol] = marketDataService.computeMarketIndicators(
          symbol = t.symbol,
          currentPrice = t.price,
          candles = t.candles,
          interval = interval
        )
      }
    }
    _multiAssetIndicators.value = map
  }

  private fun startMarketLoop() {
    viewModelScope.launch(Dispatchers.Default) {
      var loopCount = 0
      while (isActive) {
        delay(2000)
        loopCount++

        val mode = _dataSourceMode.value
        if (mode == DataSourceMode.LIVE_API && loopCount % 2 == 0) {
          // Poll live Binance data periodically
          refreshLiveData()
        } else if (mode == DataSourceMode.SIMULATION) {
          // Advance synthetic simulation ticks
          val updatedTickers = marketEngine.nextTick()
          _marketTickers.value = updatedTickers

          val currentSym = _selectedSymbol.value
          _orderBook.value = marketEngine.generateOrderBook(currentSym)
          _marketRegime.value = marketEngine.detectMarketRegime(currentSym)
          recalculateSimulationIndicators()
        }

        val currentTickers = _marketTickers.value

        // Update execution engine mark-to-market and check limit fills / liquidations
        val closedTrades = executionEngine.onTick(currentTickers)
        for (trade in closedTrades) {
          repository.insertTradeLog(trade)
        }

        // Run active quantitative strategies
        val currentStrats = strategies.value
        val signals = strategyRunner.evaluateStrategies(currentStrats, currentTickers)

        for (sig in signals) {
          val strat = currentStrats.firstOrNull { it.id == sig.strategyId }
          if (strat != null && strat.lastSignal != sig.signal) {
            repository.updateStrategy(strat.copy(lastSignal = sig.signal))
          }
        }

        // Update observable states
        _positions.value = executionEngine.positions
        _activeOrders.value = executionEngine.activeOrders
        _portfolio.value = executionEngine.account
        _invariantStatus.value = executionEngine.auditInvariants()
      }
    }
  }

  fun submitOrder(
    side: OrderSide,
    type: OrderType,
    price: Double,
    quantity: Double,
    leverage: Int
  ) {
    viewModelScope.launch {
      val (success, msg) = executionEngine.submitOrder(
        symbol = _selectedSymbol.value,
        side = side,
        type = type,
        price = price,
        quantity = quantity,
        leverage = leverage
      )
      _positions.value = executionEngine.positions
      _activeOrders.value = executionEngine.activeOrders
      _portfolio.value = executionEngine.account
      _invariantStatus.value = executionEngine.auditInvariants()
      _userFeedback.value = msg
    }
  }

  fun closePosition(positionId: String) {
    viewModelScope.launch {
      val pos = executionEngine.positions.firstOrNull { it.id == positionId } ?: return@launch
      val ticker = _marketTickers.value.firstOrNull { it.symbol == pos.symbol } ?: marketEngine.getTicker(pos.symbol)
      val trade = executionEngine.closePosition(positionId, ticker.price, "MANUAL_CLOSE")
      if (trade != null) {
        repository.insertTradeLog(trade)
        _positions.value = executionEngine.positions
        _portfolio.value = executionEngine.account
        _invariantStatus.value = executionEngine.auditInvariants()
        val isRu = _language.value == AppLanguage.RU
        _userFeedback.value = if (isRu) {
          "Позиция закрыта: PnL $${"%.2f".format(trade.pnl)} (${"%.2f".format(trade.pnlPercent)}%)"
        } else {
          "Position closed: PnL $${"%.2f".format(trade.pnl)} (${"%.2f".format(trade.pnlPercent)}%)"
        }
      }
    }
  }

  fun cancelOrder(orderId: String) {
    viewModelScope.launch {
      if (executionEngine.cancelOrder(orderId)) {
        _activeOrders.value = executionEngine.activeOrders
        val isRu = _language.value == AppLanguage.RU
        _userFeedback.value = if (isRu) "Ордер $orderId отменён" else "Order $orderId cancelled"
      }
    }
  }

  fun toggleStrategy(strategyId: String) {
    viewModelScope.launch(Dispatchers.IO) {
      val strat = strategies.value.firstOrNull { it.id == strategyId } ?: return@launch
      val updated = strat.copy(active = !strat.active)
      repository.updateStrategy(updated)
      val lang = _language.value
      val name = SentinelStrings.strategyName(lang, strat.id, strat.name)
      _userFeedback.value = if (lang == AppLanguage.RU) {
        "$name: ${if (updated.active) "АКТИВНА" else "НА ПАУЗЕ"}"
      } else {
        "${strat.name} is now ${if (updated.active) "ACTIVE" else "PAUSED"}"
      }
    }
  }

  fun saveStrategy(strategy: Strategy) {
    viewModelScope.launch(Dispatchers.IO) {
      repository.insertStrategy(strategy)
      val isRu = _language.value == AppLanguage.RU
      _userFeedback.value = if (isRu) "Стратегия сохранена: ${strategy.name}" else "Strategy saved: ${strategy.name}"
    }
  }

  fun deleteStrategy(strategyId: String) {
    viewModelScope.launch(Dispatchers.IO) {
      repository.deleteStrategy(strategyId)
      val isRu = _language.value == AppLanguage.RU
      _userFeedback.value = if (isRu) "Стратегия удалена" else "Strategy removed"
    }
  }

  fun runBacktest(strategyId: String) {
    viewModelScope.launch(Dispatchers.Default) {
      _isBacktesting.value = true
      val strat = strategies.value.firstOrNull { it.id == strategyId }
        ?: strategies.value.firstOrNull()
        ?: return@launch

      val scenario = backtestScenarios.firstOrNull { it.id == _selectedScenarioId.value }
        ?: backtestScenarios.first()

      val result = backtestingEngine.runBacktest(strat, scenario, initialCapital = 100000.0)
      val mcResult = backtestingEngine.runMonteCarlo(result)

      _currentBacktest.value = result
      _currentMonteCarlo.value = mcResult
      _isBacktesting.value = false
      val isRu = _language.value == AppLanguage.RU
      _userFeedback.value = if (isRu) {
        "Бэктест завершён: Доходность ${"%.2f".format(result.totalReturnPct)}%, Шарп ${"%.2f".format(result.sharpeRatio)}"
      } else {
        "Backtest completed: Return ${"%.2f".format(result.totalReturnPct)}%, Sharpe ${"%.2f".format(result.sharpeRatio)}"
      }
    }
  }

  fun resetPortfolio() {
    viewModelScope.launch(Dispatchers.IO) {
      executionEngine.resetAccount(100000.0)
      repository.clearTrades()
      _positions.value = executionEngine.positions
      _activeOrders.value = executionEngine.activeOrders
      _portfolio.value = executionEngine.account
      _invariantStatus.value = executionEngine.auditInvariants()
      val isRu = _language.value == AppLanguage.RU
      _userFeedback.value = if (isRu) {
        "Портфель и журнал сделок сброшены до начальных $100,000.00"
      } else {
        "Portfolio and trade blotter reset to initial $100,000.00"
      }
    }
  }

  fun depositSimulationFunds(amount: Double) {
    viewModelScope.launch {
      executionEngine.deposit(amount)
      _portfolio.value = executionEngine.account
      _invariantStatus.value = executionEngine.auditInvariants()
      val isRu = _language.value == AppLanguage.RU
      _userFeedback.value = if (isRu) {
        "Пополнено +$${"%,.2f".format(amount)} симуляционного капитала"
      } else {
        "Deposited $${"%,.2f".format(amount)} simulation capital"
      }
    }
  }
}
