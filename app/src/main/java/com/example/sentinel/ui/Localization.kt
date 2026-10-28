package com.example.sentinel.ui

import androidx.compose.runtime.compositionLocalOf
import com.example.sentinel.domain.model.AssetCategory
import com.example.sentinel.domain.model.MarketRegimeType
import com.example.sentinel.domain.model.OrderSide
import com.example.sentinel.domain.model.OrderType
import com.example.sentinel.domain.model.StrategyType

enum class AppLanguage(val code: String, val displayLabel: String) {
  RU("ru", "RU"),
  EN("en", "EN")
}

val LocalAppLanguage = compositionLocalOf { AppLanguage.RU }

object SentinelStrings {
  fun tr(lang: AppLanguage, ru: String, en: String): String =
    if (lang == AppLanguage.RU) ru else en

  fun categoryTitle(lang: AppLanguage, category: AssetCategory): String = when (category) {
    AssetCategory.CRYPTO -> tr(lang, "КРИПТО", "CRYPTO")
    AssetCategory.EQUITY -> tr(lang, "АКЦИИ", "EQUITY")
    AssetCategory.COMMODITY -> tr(lang, "СЫРЬЁ", "COMMODITY")
    AssetCategory.FOREX -> tr(lang, "ФОРЕКС", "FOREX")
  }

  fun tickerName(lang: AppLanguage, symbol: String, fallback: String): String {
    if (lang == AppLanguage.EN) return fallback
    return when (symbol) {
      "BTC/USDT" -> "Биткоин / Tether"
      "ETH/USDT" -> "Эфириум / Tether"
      "SOL/USDT" -> "Solana / Tether"
      "BNB/USDT" -> "BNB / Tether"
      "XRP/USDT" -> "Ripple / Tether"
      "NVDA" -> "NVIDIA Corp."
      "XAU/USD" -> "Золото / Доллар США"
      "EUR/USD" -> "Евро / Доллар США"
      else -> fallback
    }
  }

  fun regimeTitle(lang: AppLanguage, type: MarketRegimeType): String = when (type) {
    MarketRegimeType.BULL_TREND -> tr(lang, "Сильный бычий тренд", "Strong Bullish Trend")
    MarketRegimeType.BEAR_TREND -> tr(lang, "Медвежий тренд", "Bearish Downtrend")
    MarketRegimeType.CHOPPY_RANGE -> tr(lang, "Боковой диапазон (флэт)", "Mean-Reverting Range")
    MarketRegimeType.VOLATILE_EXPANSION -> tr(lang, "Импульс высокой волатильности", "High Volatility Squeeze")
  }

  fun orderFlowBias(lang: AppLanguage, raw: String): String {
    if (lang == AppLanguage.EN) return raw
    return when {
      raw.contains("Aggressive Buy", ignoreCase = true) -> "Агрессивные покупки"
      raw.contains("Buy Absorption", ignoreCase = true) -> "Поглощение спросом"
      raw.contains("Aggressive Sell", ignoreCase = true) -> "Агрессивные продажи"
      raw.contains("Balanced", ignoreCase = true) -> "Баланс потока ордеров"
      raw.contains("Bid", ignoreCase = true) -> "Перевес покупателей"
      raw.contains("Ask", ignoreCase = true) -> "Перевес продавцов"
      else -> raw
    }
  }

  fun consensusSignal(lang: AppLanguage, signal: String): String {
    if (lang == AppLanguage.EN) return signal
    return when (signal.uppercase()) {
      "STRONG BUY" -> "АКТИВНО ПОКУПАТЬ"
      "BUY" -> "ПОКУПАТЬ"
      "STRONG SELL" -> "АКТИВНО ПРОДАВАТЬ"
      "SELL" -> "ПРОДАВАТЬ"
      "HOLD", "NEUTRAL" -> "ДЕРЖАТЬ"
      else -> signal
    }
  }

  fun orderTypeLabel(lang: AppLanguage, type: OrderType): String = when (type) {
    OrderType.MARKET -> tr(lang, "РЫНОЧНЫЙ", "MARKET")
    OrderType.LIMIT -> tr(lang, "ЛИМИТНЫЙ", "LIMIT")
    OrderType.STOP_LOSS -> tr(lang, "СТОП-ЛОСС", "STOP_LOSS")
  }

  fun orderSideLabel(lang: AppLanguage, side: OrderSide): String = when (side) {
    OrderSide.BUY -> tr(lang, "ПОКУПКА", "BUY")
    OrderSide.SELL -> tr(lang, "ПРОДАЖА", "SELL")
  }

  fun strategyTypeLabel(lang: AppLanguage, type: StrategyType): String = when (type) {
    StrategyType.MOMENTUM_TREND -> tr(lang, "Импульс / Тренд", "MOMENTUM TREND")
    StrategyType.MEAN_REVERSION -> tr(lang, "Возврат к среднему", "MEAN REVERSION")
    StrategyType.GRID_TRADING -> tr(lang, "Сеточная торговля", "GRID TRADING")
    StrategyType.VOLATILITY_BREAKOUT -> tr(lang, "Пробой волатильности", "VOLATILITY BREAKOUT")
    StrategyType.STAT_ARBITRAGE -> tr(lang, "Стат. арбитраж", "STAT ARBITRAGE")
  }

  fun strategyTypeShort(lang: AppLanguage, type: StrategyType): String = when (type) {
    StrategyType.MOMENTUM_TREND -> tr(lang, "ТРЕНД", "MOMENT")
    StrategyType.MEAN_REVERSION -> tr(lang, "ВОЗВРАТ", "MEAN_R")
    StrategyType.GRID_TRADING -> tr(lang, "СЕТКА", "GRID_T")
    StrategyType.VOLATILITY_BREAKOUT -> tr(lang, "ПРОБОЙ", "VOLAT")
    StrategyType.STAT_ARBITRAGE -> tr(lang, "АРБИТР", "STAT_A")
  }

  fun scenarioName(lang: AppLanguage, id: String, fallback: String): String {
    if (lang == AppLanguage.EN) return fallback
    return when (id) {
      "scen_bull" -> "Бычье ралли 2024 (+52%)"
      "scen_crash" -> "Чёрный лебедь (обвал -36%)"
      "scen_chop" -> "Высоковолатильный боковик"
      "scen_squeeze" -> "Шорт-сквиз и пробой"
      else -> when {
        fallback.contains("2024 Bull", ignoreCase = true) -> "Бычье ралли 2024 (+52%)"
        fallback.contains("Black Swan", ignoreCase = true) -> "Чёрный лебедь (обвал -36%)"
        fallback.contains("Choppy", ignoreCase = true) -> "Высоковолатильный боковик"
        else -> fallback
      }
    }
  }

  fun strategyName(lang: AppLanguage, id: String, fallback: String): String {
    if (lang == AppLanguage.EN) return fallback
    return when (id) {
      "strat_momentum_btc" -> "Альфа Тренд (пересечение EMA)"
      "strat_mean_rev_eth" -> "Возврат к среднему Боллинджера"
      "strat_grid_sol" -> "Динамическая сеточная матрица"
      "strat_breakout_nvda" -> "Пробой сжатия Дончиана"
      "strat_stat_arb" -> "Парный арбитраж (BTC / ETH)"
      else -> fallback
    }
  }

  fun strategyDescription(lang: AppLanguage, id: String, fallback: String): String {
    if (lang == AppLanguage.EN) return fallback
    return when (id) {
      "strat_momentum_btc" -> "Пересечение двух экспоненциальных скользящих средних (EMA) с трейлинг-стопом по волатильности ATR."
      "strat_mean_rev_eth" -> "Отслеживает статистические экстремумы перепроданности/перекупленности полос Боллинджера с подтверждением RSI."
      "strat_grid_sol" -> "Размещает геометрические уровни лимитной сетки для сбора внутридневной волатильности в боковике."
      "strat_breakout_nvda" -> "Определяет фазу низкой волатильности с последующим импульсным пробоем на росте объёмов."
      "strat_stat_arb" -> "Отслеживание коинтеграционного спреда с входом на возврат к среднему при отклонении в 2 сигмы."
      else -> fallback
    }
  }

  fun tradeReason(lang: AppLanguage, reason: String): String {
    if (lang == AppLanguage.EN) return reason
    return when (reason) {
      "MANUAL_CLOSE" -> "Ручное закрытие"
      "TAKE_PROFIT" -> "Тейк-профит"
      "STOP_LOSS" -> "Стоп-лосс"
      "LIQUIDATION" -> "Ликвидация"
      "SIGNAL_REVERSAL" -> "Разворот сигнала"
      else -> reason
    }
  }
}
