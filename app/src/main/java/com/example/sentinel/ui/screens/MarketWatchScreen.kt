package com.example.sentinel.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sentinel.domain.model.DataSourceMode
import com.example.sentinel.domain.model.MarketIndicators
import com.example.sentinel.domain.model.MarketTicker
import com.example.sentinel.ui.AppLanguage
import com.example.sentinel.ui.LocalAppLanguage
import com.example.sentinel.ui.SentinelStrings
import com.example.sentinel.ui.SentinelStrings.tr
import com.example.sentinel.ui.SentinelViewModel
import com.example.sentinel.ui.components.InteractiveChart
import com.example.sentinel.ui.components.MarketIndicatorsComponent
import com.example.sentinel.ui.components.OrderBookComponent
import com.example.ui.theme.SentinelBearRed
import com.example.ui.theme.SentinelBullGreen
import com.example.ui.theme.SentinelCyan
import com.example.ui.theme.SentinelGold
import com.example.ui.theme.SentinelSurfaceCard
import com.example.ui.theme.SentinelSurfaceVariant
import com.example.ui.theme.SentinelTextMuted
import com.example.ui.theme.SentinelTextPrimary
import com.example.ui.theme.SentinelTextSecondary

@Composable
fun MarketWatchScreen(
  viewModel: SentinelViewModel,
  onNavigateToTrade: () -> Unit
) {
  val lang = LocalAppLanguage.current
  val tickers by viewModel.marketTickers.collectAsState()
  val selectedSym by viewModel.selectedSymbol.collectAsState()
  val selectedInterval by viewModel.selectedInterval.collectAsState()
  val orderBook by viewModel.orderBook.collectAsState()
  val regime by viewModel.marketRegime.collectAsState()
  val mode by viewModel.dataSourceMode.collectAsState()
  val apiStatus by viewModel.apiStatus.collectAsState()
  val marketIndicators by viewModel.marketIndicators.collectAsState()
  val multiAssetIndicators by viewModel.multiAssetIndicators.collectAsState()
  val isRefreshing by viewModel.isRefreshingLive.collectAsState()

  val currentTicker = tickers.firstOrNull { it.symbol == selectedSym } ?: tickers.first()
  val isPositive = currentTicker.changePercent24h >= 0

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 12.dp)
  ) {
    // 1. Data Source Feed Control Banner (Retrofit Live API vs Simulation)
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("dashboard_feed_banner"),
      shape = RoundedCornerShape(14.dp),
      color = SentinelSurfaceCard
    ) {
      Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterChip(
              selected = mode == DataSourceMode.LIVE_API,
              onClick = { viewModel.setDataSourceMode(DataSourceMode.LIVE_API) },
              label = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Box(
                    modifier = Modifier
                      .size(6.dp)
                      .background(
                        if (apiStatus.isOnline) SentinelBullGreen else SentinelGold,
                        CircleShape
                      )
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Live API (Binance)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
              },
              modifier = Modifier.testTag("mode_live_api_chip"),
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = SentinelCyan.copy(alpha = 0.2f),
                selectedLabelColor = SentinelCyan,
                containerColor = SentinelSurfaceVariant,
                labelColor = SentinelTextMuted
              )
            )

            FilterChip(
              selected = mode == DataSourceMode.SIMULATION,
              onClick = { viewModel.setDataSourceMode(DataSourceMode.SIMULATION) },
              label = { Text(tr(lang, "Симуляция", "Simulation"), fontSize = 11.sp, fontWeight = FontWeight.Bold) },
              modifier = Modifier.testTag("mode_sim_chip"),
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = SentinelGold.copy(alpha = 0.2f),
                selectedLabelColor = SentinelGold,
                containerColor = SentinelSurfaceVariant,
                labelColor = SentinelTextMuted
              )
            )
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            if (mode == DataSourceMode.LIVE_API) {
              Text(
                if (apiStatus.latencyMs > 0) "${apiStatus.latencyMs}${tr(lang, "мс", "ms")}" else tr(lang, "В сети", "Live"),
                color = if (apiStatus.isOnline) SentinelBullGreen else SentinelGold,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold
              )
            }

            IconButton(
              onClick = { viewModel.refreshLiveData() },
              modifier = Modifier
                .size(32.dp)
                .testTag("refresh_live_btn")
            ) {
              if (isRefreshing) {
                CircularProgressIndicator(
                  modifier = Modifier.size(16.dp),
                  color = SentinelCyan,
                  strokeWidth = 2.dp
                )
              } else {
                Icon(
                  Icons.Default.Refresh,
                  contentDescription = tr(lang, "Обновить данные", "Refresh Live Data"),
                  tint = SentinelCyan,
                  modifier = Modifier.size(18.dp)
                )
              }
            }
          }
        }

        // Retrofit Service Layer Status Sub-line
        Text(
          apiStatus.message,
          color = SentinelTextMuted,
          fontSize = 10.sp,
          fontFamily = FontFamily.Monospace
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    // 2. Top Ticker Selection Horizontal Scroll with Live Consensus Pill
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      tickers.forEach { ticker ->
        val selected = ticker.symbol == selectedSym
        val ind = multiAssetIndicators[ticker.symbol]
        FilterChip(
          selected = selected,
          onClick = { viewModel.selectSymbol(ticker.symbol) },
          label = {
            Column(modifier = Modifier.padding(vertical = 3.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(ticker.symbol, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                if (ind != null) {
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    "RSI ${"%.0f".format(ind.rsi14)}",
                    fontSize = 9.sp,
                    color = SentinelCyan,
                    fontFamily = FontFamily.Monospace
                  )
                }
              }
              Text(
                "$${"%,.2f".format(ticker.price)} (${if (ticker.changePercent24h >= 0) "+" else ""}${"%.2f".format(ticker.changePercent24h)}%)",
                fontSize = 10.sp,
                color = if (ticker.changePercent24h >= 0) SentinelBullGreen else SentinelBearRed
              )
            }
          },
          modifier = Modifier.testTag("ticker_chip_${ticker.symbol.replace("/", "_")}"),
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = SentinelCyan.copy(alpha = 0.2f),
            selectedLabelColor = SentinelCyan,
            containerColor = SentinelSurfaceCard,
            labelColor = SentinelTextSecondary
          )
        )
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // 3. Hero Ticker & 24h Range Indicator Card
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
      color = SentinelSurfaceCard
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                SentinelStrings.tickerName(lang, currentTicker.symbol, currentTicker.name),
                color = SentinelTextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
              )
              Spacer(modifier = Modifier.width(6.dp))
              Box(
                modifier = Modifier
                  .background(SentinelSurfaceVariant, RoundedCornerShape(4.dp))
                  .padding(horizontal = 6.dp, vertical = 2.dp)
              ) {
                Text(
                  SentinelStrings.categoryTitle(lang, currentTicker.category),
                  color = SentinelCyan,
                  fontSize = 9.sp,
                  fontWeight = FontWeight.Bold
                )
              }
              Spacer(modifier = Modifier.width(6.dp))
              Box(
                modifier = Modifier
                  .background(SentinelCyan.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                  .padding(horizontal = 6.dp, vertical = 2.dp)
              ) {
                Text(
                  selectedInterval.uppercase(),
                  color = SentinelCyan,
                  fontSize = 9.sp,
                  fontWeight = FontWeight.Bold
                )
              }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
              "$${"%,.2f".format(currentTicker.price)}",
              color = SentinelTextPrimary,
              fontSize = 28.sp,
              fontWeight = FontWeight.ExtraBold,
              fontFamily = FontFamily.Monospace
            )
          }

          Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isPositive) SentinelBullGreen.copy(alpha = 0.15f) else SentinelBearRed.copy(alpha = 0.15f)
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                if (isPositive) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                contentDescription = null,
                tint = if (isPositive) SentinelBullGreen else SentinelBearRed,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                "${if (isPositive) "+" else ""}${"%.2f".format(currentTicker.changePercent24h)}%",
                color = if (isPositive) SentinelBullGreen else SentinelBearRed,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 24h Low-to-High Range Position Bar
        val rangeSpan = (currentTicker.high24h - currentTicker.low24h).coerceAtLeast(0.0001)
        val rangePos = ((currentTicker.price - currentTicker.low24h) / rangeSpan).toFloat().coerceIn(0f, 1f)
        LinearProgressIndicator(
          progress = { rangePos },
          modifier = Modifier
            .fillMaxWidth()
            .height(5.dp),
          color = if (isPositive) SentinelBullGreen else SentinelBearRed,
          trackColor = SentinelSurfaceVariant
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column {
            Text(tr(lang, "Мин 24ч", "24h Low"), color = SentinelTextMuted, fontSize = 11.sp)
            Text(
              "$${"%,.2f".format(currentTicker.low24h)}",
              color = SentinelTextPrimary,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              fontFamily = FontFamily.Monospace
            )
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(tr(lang, "Объём 24ч", "24h Vol"), color = SentinelTextMuted, fontSize = 11.sp)
            Text(
              "$${"%.1fM".format(currentTicker.volume24h / 1_000_000.0)}",
              color = SentinelTextPrimary,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              fontFamily = FontFamily.Monospace
            )
          }
          Column(horizontalAlignment = Alignment.End) {
            Text(tr(lang, "Макс 24ч", "24h High"), color = SentinelTextMuted, fontSize = 11.sp)
            Text(
              "$${"%,.2f".format(currentTicker.high24h)}",
              color = SentinelTextPrimary,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              fontFamily = FontFamily.Monospace
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // 4. Market Regime & Telemetry Banner
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(12.dp),
      color = Color(0xFF0F1B2F)
    ) {
      Row(
        modifier = Modifier.padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(36.dp)
            .background(SentinelCyan.copy(alpha = 0.2f), CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Icon(Icons.Default.Psychology, contentDescription = null, tint = SentinelCyan, modifier = Modifier.size(20.dp))
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              SentinelStrings.regimeTitle(lang, regime.type),
              color = SentinelCyan,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              "${regime.confidencePct}% ${tr(lang, "точн.", "Conf.")}",
              color = SentinelGold,
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold
            )
          }
          Text(
            "RSI: ${"%.1f".format(marketIndicators?.rsi14 ?: regime.rsi)} | ${tr(lang, "Вол", "Vol")}: ${"%.1f".format(marketIndicators?.volatilityAnnualizedPct ?: regime.volatilityAnnualized)}% | ${SentinelStrings.orderFlowBias(lang, regime.orderFlowBias)}",
            color = SentinelTextMuted,
            fontSize = 10.sp
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // 5. Interactive Technical Chart with Historical Overlays & Retrofit Timeframe Selector
    InteractiveChart(
      candles = currentTicker.candles,
      indicators = marketIndicators,
      selectedInterval = selectedInterval,
      onIntervalChange = { viewModel.selectInterval(it) }
    )

    Spacer(modifier = Modifier.height(14.dp))

    // 6. Real-Time and Historical Technical Indicators Dashboard Panel
    MarketIndicatorsComponent(indicators = marketIndicators)

    Spacer(modifier = Modifier.height(14.dp))

    // 7. Multi-Asset Technical Scanner Matrix (All Watchlist Assets)
    MultiAssetIndicatorScannerCard(
      tickers = tickers,
      indicatorsMap = multiAssetIndicators,
      selectedSymbol = selectedSym,
      lang = lang,
      onSelectSymbol = { viewModel.selectSymbol(it) }
    )

    Spacer(modifier = Modifier.height(14.dp))

    // 8. Order Book Component
    OrderBookComponent(orderBook = orderBook)

    Spacer(modifier = Modifier.height(16.dp))

    // 9. Fast Action Trade Dock Buttons
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Button(
        onClick = onNavigateToTrade,
        modifier = Modifier
          .weight(1f)
          .height(48.dp)
          .testTag("quick_buy_button"),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = SentinelBullGreen)
      ) {
        Icon(Icons.Default.ArrowUpward, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(tr(lang, "ЛОНГ / КУПИТЬ", "LONG / BUY"), color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 13.sp)
      }

      Button(
        onClick = onNavigateToTrade,
        modifier = Modifier
          .weight(1f)
          .height(48.dp)
          .testTag("quick_sell_button"),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = SentinelBearRed)
      ) {
        Icon(Icons.Default.ArrowDownward, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(tr(lang, "ШОРТ / ПРОДАТЬ", "SHORT / SELL"), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
      }
    }

    Spacer(modifier = Modifier.height(16.dp))
  }
}

@Composable
private fun MultiAssetIndicatorScannerCard(
  tickers: List<MarketTicker>,
  indicatorsMap: Map<String, MarketIndicators>,
  selectedSymbol: String,
  lang: AppLanguage,
  onSelectSymbol: (String) -> Unit
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("multi_asset_scanner_card"),
    shape = RoundedCornerShape(16.dp),
    color = SentinelSurfaceCard
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(30.dp)
            .background(SentinelGold.copy(alpha = 0.16f), CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Icon(Icons.Default.Radar, contentDescription = null, tint = SentinelGold, modifier = Modifier.size(16.dp))
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text(
            tr(lang, "Мульти-активный сканер индикаторов", "Multi-Asset Indicator Matrix"),
            color = SentinelTextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
          )
          Text(
            tr(lang, "Сводка RSI, EMA и консенсуса по всем рынкам", "Cross-market RSI, EMA & technical consensus matrix"),
            color = SentinelTextMuted,
            fontSize = 10.sp
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        tickers.forEach { t ->
          val ind = indicatorsMap[t.symbol]
          val isSelected = t.symbol == selectedSymbol
          val sig = ind?.consensusSignal ?: "NEUTRAL"
          val sigColor = when (sig) {
            "STRONG BUY", "BUY" -> SentinelBullGreen
            "STRONG SELL", "SELL" -> SentinelBearRed
            else -> SentinelGold
          }

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .background(
                if (isSelected) SentinelCyan.copy(alpha = 0.12f) else SentinelSurfaceVariant.copy(alpha = 0.45f),
                RoundedCornerShape(10.dp)
              )
              .clickable { onSelectSymbol(t.symbol) }
              .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1.2f)) {
              Text(t.symbol, color = SentinelTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
              Text(
                "$${"%,.2f".format(t.price)}",
                color = SentinelTextSecondary,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace
              )
            }

            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
              Text("RSI(14)", color = SentinelTextMuted, fontSize = 9.sp)
              Text(
                "%.1f".format(ind?.rsi14 ?: 50.0),
                color = SentinelCyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
              )
            }

            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
              Text(tr(lang, "Вол.", "Vol%"), color = SentinelTextMuted, fontSize = 9.sp)
              Text(
                "${"%.0f".format(ind?.volatilityAnnualizedPct ?: 35.0)}%",
                color = SentinelGold,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
              )
            }

            Box(
              modifier = Modifier
                .background(sigColor.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                .padding(horizontal = 7.dp, vertical = 4.dp)
            ) {
              Text(
                SentinelStrings.consensusSignal(lang, sig),
                color = sigColor,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold
              )
            }
          }
        }
      }
    }
  }
}
