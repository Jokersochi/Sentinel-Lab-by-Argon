package com.example.sentinel.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sentinel.domain.model.MarketIndicators
import com.example.sentinel.ui.AppLanguage
import com.example.sentinel.ui.LocalAppLanguage
import com.example.sentinel.ui.SentinelStrings
import com.example.sentinel.ui.SentinelStrings.tr
import com.example.ui.theme.SentinelBearRed
import com.example.ui.theme.SentinelBullGreen
import com.example.ui.theme.SentinelCyan
import com.example.ui.theme.SentinelGold
import com.example.ui.theme.SentinelGridLine
import com.example.ui.theme.SentinelPurple
import com.example.ui.theme.SentinelSurfaceCard
import com.example.ui.theme.SentinelSurfaceVariant
import com.example.ui.theme.SentinelTextMuted
import com.example.ui.theme.SentinelTextPrimary
import com.example.ui.theme.SentinelTextSecondary
import kotlin.math.abs
import kotlin.math.max

@Composable
fun MarketIndicatorsComponent(
  indicators: MarketIndicators?,
  modifier: Modifier = Modifier
) {
  val lang = LocalAppLanguage.current
  var isExpanded by remember { mutableStateOf(true) }
  var selectedCategory by remember { mutableIntStateOf(0) } // 0 = All, 1 = Oscillators, 2 = Trend, 3 = Volatility

  if (indicators == null) {
    Surface(
      modifier = modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
      color = SentinelSurfaceCard
    ) {
      Box(modifier = Modifier.padding(16.dp), contentAlignment = Alignment.Center) {
        Text(
          tr(lang, "Загрузка рыночных индикаторов...", "Fetching live market indicators..."),
          color = SentinelTextMuted,
          fontSize = 12.sp
        )
      }
    }
    return
  }

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("market_indicators_dashboard"),
    shape = RoundedCornerShape(16.dp),
    color = SentinelSurfaceCard
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      // Header with expand toggle & live consensus badge
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clickable { isExpanded = !isExpanded }
          .testTag("toggle_indicators_btn"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .background(SentinelCyan.copy(alpha = 0.15f), CircleShape),
            contentAlignment = Alignment.Center
          ) {
            Icon(Icons.Default.Analytics, contentDescription = null, tint = SentinelCyan, modifier = Modifier.size(18.dp))
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              tr(lang, "Панель индикаторов (Live и История)", "Real-Time & Historical Indicators"),
              color = SentinelTextPrimary,
              fontSize = 14.sp,
              fontWeight = FontWeight.Bold
            )
            Text(
              tr(
                lang,
                "Таймфрейм ${indicators.interval.uppercase()} • ${indicators.candleCount} исторических свечей",
                "Interval ${indicators.interval.uppercase()} • ${indicators.candleCount} historical klines"
              ),
              color = SentinelTextMuted,
              fontSize = 10.sp
            )
          }
        }

        val consensusColor = when (indicators.consensusSignal) {
          "STRONG BUY", "BUY" -> SentinelBullGreen
          "STRONG SELL", "SELL" -> SentinelBearRed
          else -> SentinelGold
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .background(consensusColor.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
              .padding(horizontal = 8.dp, vertical = 4.dp)
          ) {
            Text(
              SentinelStrings.consensusSignal(lang, indicators.consensusSignal),
              color = consensusColor,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 11.sp
            )
          }
          Spacer(modifier = Modifier.width(4.dp))
          Icon(
            if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
            contentDescription = null,
            tint = SentinelTextMuted,
            modifier = Modifier.size(20.dp)
          )
        }
      }

      AnimatedVisibility(visible = isExpanded) {
        Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {

          // 1. Technical Consensus Score Gauge & Sub-Signal Summary
          ConsensusSummaryStrip(indicators = indicators, lang = lang)

          // 2. Category Filter Tabs
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            val categories = listOf(
              tr(lang, "Все метрики", "All Metrics"),
              tr(lang, "Осцилляторы (RSI/MACD)", "Oscillators"),
              tr(lang, "Тренд (EMA/BB)", "Trend & Bands"),
              tr(lang, "Волатильность и Уровни", "Volatility & Pivots")
            )
            categories.forEachIndexed { idx, title ->
              FilterChip(
                selected = selectedCategory == idx,
                onClick = { selectedCategory = idx },
                label = { Text(title, fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("indicator_cat_$idx"),
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = SentinelCyan.copy(alpha = 0.2f),
                  selectedLabelColor = SentinelCyan,
                  containerColor = SentinelSurfaceVariant.copy(alpha = 0.5f),
                  labelColor = SentinelTextMuted
                )
              )
            }
          }

          // Section A: Oscillators (Real-Time + Historical RSI-14 & Historical MACD Histogram)
          if (selectedCategory == 0 || selectedCategory == 1) {
            RsiHistoricalCard(indicators = indicators, lang = lang)
            MacdHistoricalCard(indicators = indicators, lang = lang)
          }

          // Section B: Trend & Moving Averages + Bollinger Bands
          if (selectedCategory == 0 || selectedCategory == 2) {
            MovingAveragesMatrixCard(indicators = indicators, lang = lang)
            BollingerChannelCard(indicators = indicators, lang = lang)
          }

          // Section C: Volatility & Classic Pivot Levels Ladder
          if (selectedCategory == 0 || selectedCategory == 3) {
            VolatilityAndPivotsCard(indicators = indicators, lang = lang)
          }
        }
      }
    }
  }
}

@Composable
private fun ConsensusSummaryStrip(indicators: MarketIndicators, lang: AppLanguage) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(SentinelSurfaceVariant.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
      .padding(10.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        tr(lang, "Индекс технического консенсуса", "Technical Consensus Score"),
        color = SentinelTextSecondary,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold
      )
      val scoreColor = when {
        indicators.consensusScore >= 15 -> SentinelBullGreen
        indicators.consensusScore <= -15 -> SentinelBearRed
        else -> SentinelGold
      }
      Text(
        "${if (indicators.consensusScore > 0) "+" else ""}${indicators.consensusScore} / 100",
        color = scoreColor,
        fontSize = 12.sp,
        fontWeight = FontWeight.ExtraBold,
        fontFamily = FontFamily.Monospace
      )
    }

    Spacer(modifier = Modifier.height(6.dp))

    //Normalized score (-100..+100 -> 0f..1f)
    val normScore = ((indicators.consensusScore + 100) / 200f).coerceIn(0f, 1f)
    LinearProgressIndicator(
      progress = { normScore },
      modifier = Modifier
        .fillMaxWidth()
        .height(6.dp),
      color = when {
        indicators.consensusScore >= 15 -> SentinelBullGreen
        indicators.consensusScore <= -15 -> SentinelBearRed
        else -> SentinelGold
      },
      trackColor = SentinelSurfaceCard
    )

    Spacer(modifier = Modifier.height(8.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      SubSignalPill(
        label = tr(lang, "Тренд EMA", "EMA Trend"),
        signal = indicators.trendSignal,
        lang = lang,
        modifier = Modifier.weight(1f)
      )
      SubSignalPill(
        label = tr(lang, "Импульс", "Momentum"),
        signal = indicators.oscillatorSignal,
        lang = lang,
        modifier = Modifier.weight(1f)
      )
      SubSignalPill(
        label = tr(lang, "Поток VWAP", "VWAP Flow"),
        signal = indicators.volumeSignal,
        lang = lang,
        modifier = Modifier.weight(1f)
      )
    }
  }
}

@Composable
private fun SubSignalPill(
  label: String,
  signal: String,
  lang: AppLanguage,
  modifier: Modifier = Modifier
) {
  val color = when (signal) {
    "BULLISH" -> SentinelBullGreen
    "BEARISH" -> SentinelBearRed
    else -> SentinelGold
  }
  val text = when (signal) {
    "BULLISH" -> tr(lang, "БЫЧИЙ", "BULLISH")
    "BEARISH" -> tr(lang, "МЕДВЕЖИЙ", "BEARISH")
    else -> tr(lang, "НЕЙТРАЛЬНО", "NEUTRAL")
  }
  Box(
    modifier = modifier
      .background(SentinelSurfaceCard.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
      .padding(horizontal = 8.dp, vertical = 5.dp)
  ) {
    Column {
      Text(label, color = SentinelTextMuted, fontSize = 9.sp)
      Text(text, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
  }
}

@Composable
private fun RsiHistoricalCard(indicators: MarketIndicators, lang: AppLanguage) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(SentinelSurfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
      .padding(10.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column {
        Text("RSI (14) — Relative Strength Index", color = SentinelTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Text(
          tr(lang, "Текущее значение и динамика за 40 свечей", "Live value & 40-bar historical trajectory"),
          color = SentinelTextMuted,
          fontSize = 9.sp
        )
      }
      val rsiColor = when {
        indicators.rsi14 < 30 -> SentinelBullGreen
        indicators.rsi14 > 70 -> SentinelBearRed
        else -> SentinelCyan
      }
      val rsiTag = when {
        indicators.rsi14 < 30 -> tr(lang, "Перепродан (<30)", "Oversold (<30)")
        indicators.rsi14 > 70 -> tr(lang, "Перекуплен (>70)", "Overbought (>70)")
        else -> tr(lang, "Нейтрально", "Neutral")
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          rsiTag,
          color = rsiColor,
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(end = 6.dp)
        )
        Text(
          "%.1f".format(indicators.rsi14),
          color = rsiColor,
          fontSize = 14.sp,
          fontWeight = FontWeight.ExtraBold,
          fontFamily = FontFamily.Monospace
        )
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    // Historical RSI Sparkline with 30 / 70 Thresholds
    if (indicators.rsiHistory.size >= 2) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(58.dp)
          .background(SentinelSurfaceCard.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
          .padding(horizontal = 6.dp, vertical = 4.dp)
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val w = size.width
          val h = size.height
          val dash = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)

          // 70 Overbought & 30 Oversold lines
          val y70 = h * (1f - 0.70f)
          val y30 = h * (1f - 0.30f)
          drawLine(SentinelBearRed.copy(alpha = 0.45f), Offset(0f, y70), Offset(w, y70), strokeWidth = 1f, pathEffect = dash)
          drawLine(SentinelBullGreen.copy(alpha = 0.45f), Offset(0f, y30), Offset(w, y30), strokeWidth = 1f, pathEffect = dash)

          val pts = indicators.rsiHistory
          val stepX = w / (pts.size - 1).coerceAtLeast(1)
          val path = Path()
          pts.forEachIndexed { i, v ->
            val x = i * stepX
            val y = (h * (1.0 - (v.coerceIn(0.0, 100.0) / 100.0))).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
          }
          drawPath(path, color = SentinelCyan, style = Stroke(width = 2f, cap = StrokeCap.Round))
        }
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 4.dp),
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text(tr(lang, "Зона перепроданности: <30", "Oversold Zone: <30"), color = SentinelBullGreen, fontSize = 9.sp)
      Text("50", color = SentinelTextMuted, fontSize = 9.sp)
      Text(tr(lang, "Зона перекупленности: >70", "Overbought Zone: >70"), color = SentinelBearRed, fontSize = 9.sp)
    }
  }
}

@Composable
private fun MacdHistoricalCard(indicators: MarketIndicators, lang: AppLanguage) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(SentinelSurfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
      .padding(10.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text("MACD (12, 26, 9)", color = SentinelTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
      Text(
        if (indicators.macdHistogram >= 0) tr(lang, "Бычий импульс", "Bullish Momentum")
        else tr(lang, "Медвежий импульс", "Bearish Momentum"),
        color = if (indicators.macdHistogram >= 0) SentinelBullGreen else SentinelBearRed,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold
      )
    }

    Spacer(modifier = Modifier.height(6.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      IndicatorStatCard(
        title = tr(lang, "Линия MACD", "MACD Line"),
        value = "%.2f".format(indicators.macdLine),
        color = if (indicators.macdLine >= 0) SentinelBullGreen else SentinelBearRed,
        modifier = Modifier.weight(1f)
      )
      IndicatorStatCard(
        title = tr(lang, "Сигнальная", "Signal Line"),
        value = "%.2f".format(indicators.macdSignal),
        color = SentinelPurple,
        modifier = Modifier.weight(1f)
      )
      IndicatorStatCard(
        title = tr(lang, "Гистограмма", "Histogram"),
        value = "${if (indicators.macdHistogram >= 0) "+" else ""}${"%.2f".format(indicators.macdHistogram)}",
        color = if (indicators.macdHistogram >= 0) SentinelBullGreen else SentinelBearRed,
        modifier = Modifier.weight(1f)
      )
    }

    // Historical MACD Histogram Bars
    if (indicators.macdHistogramHistory.size >= 2) {
      Spacer(modifier = Modifier.height(6.dp))
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .background(SentinelSurfaceCard.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
          .padding(horizontal = 6.dp, vertical = 4.dp)
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val w = size.width
          val h = size.height
          val midY = h / 2f
          drawLine(SentinelGridLine, Offset(0f, midY), Offset(w, midY), strokeWidth = 1f)

          val hist = indicators.macdHistogramHistory
          val maxAbs = hist.maxOfOrNull { abs(it) }?.coerceAtLeast(0.0001) ?: 1.0
          val stepX = w / hist.size.coerceAtLeast(1)
          val barW = (stepX * 0.65f).coerceAtLeast(2f)

          hist.forEachIndexed { i, v ->
            val x = i * stepX + (stepX - barW) / 2f
            val ratio = (abs(v) / maxAbs).toFloat().coerceIn(0.05f, 1f)
            val barH = ratio * (midY * 0.9f)
            val color = if (v >= 0) SentinelBullGreen else SentinelBearRed
            val topY = if (v >= 0) midY - barH else midY
            drawRect(
              color = color.copy(alpha = 0.85f),
              topLeft = Offset(x, topY),
              size = Size(barW, max(2f, barH))
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MovingAveragesMatrixCard(indicators: MarketIndicators, lang: AppLanguage) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(SentinelSurfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
      .padding(10.dp)
  ) {
    Text(
      tr(lang, "Скользящие средние и отклонение от цены", "Moving Averages & Price Spread"),
      color = SentinelTextSecondary,
      fontSize = 11.sp,
      fontWeight = FontWeight.SemiBold
    )
    Spacer(modifier = Modifier.height(6.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      MaSpreadTile(
        title = tr(lang, "EMA 9 (Быстр.)", "EMA 9 (Fast)"),
        maValue = indicators.ema9,
        currentPrice = indicators.currentPrice,
        accent = SentinelCyan,
        modifier = Modifier.weight(1f)
      )
      MaSpreadTile(
        title = tr(lang, "EMA 21 (Сред.)", "EMA 21 (Mid)"),
        maValue = indicators.ema21,
        currentPrice = indicators.currentPrice,
        accent = SentinelGold,
        modifier = Modifier.weight(1f)
      )
      MaSpreadTile(
        title = tr(lang, "EMA 50 (Тренд)", "EMA 50 (Trend)"),
        maValue = indicators.ema50,
        currentPrice = indicators.currentPrice,
        accent = SentinelPurple,
        modifier = Modifier.weight(1f)
      )
    }
  }
}

@Composable
private fun MaSpreadTile(
  title: String,
  maValue: Double,
  currentPrice: Double,
  accent: Color,
  modifier: Modifier = Modifier
) {
  val diffPct = if (maValue > 0) ((currentPrice - maValue) / maValue) * 100.0 else 0.0
  val isAbove = currentPrice >= maValue
  Box(
    modifier = modifier
      .background(SentinelSurfaceCard.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
      .padding(8.dp)
  ) {
    Column {
      Text(title, color = SentinelTextMuted, fontSize = 9.sp)
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        "$${"%,.2f".format(maValue)}",
        color = accent,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Monospace
      )
      Text(
        "${if (isAbove) "+" else ""}${"%.2f".format(diffPct)}%",
        color = if (isAbove) SentinelBullGreen else SentinelBearRed,
        fontSize = 9.sp,
        fontFamily = FontFamily.Monospace
      )
    }
  }
}

@Composable
private fun BollingerChannelCard(indicators: MarketIndicators, lang: AppLanguage) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(SentinelSurfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
      .padding(10.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text(
        tr(lang, "Полосы Боллинджера (20, 2σ)", "Bollinger Bands (20, 2σ)"),
        color = SentinelTextSecondary,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold
      )
      Text(
        "${tr(lang, "Ширина", "Bandwidth")}: ${"%.2f".format(indicators.bollingerBandwidthPct)}% • %B: ${"%.2f".format(indicators.bollingerPercentB)}",
        color = SentinelCyan,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold
      )
    }
    Spacer(modifier = Modifier.height(6.dp))
    LinearProgressIndicator(
      progress = { indicators.bollingerPercentB.toFloat().coerceIn(0f, 1f) },
      modifier = Modifier
        .fillMaxWidth()
        .height(5.dp),
      color = SentinelPurple,
      trackColor = SentinelSurfaceCard
    )
    Spacer(modifier = Modifier.height(5.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text("${tr(lang, "Низ", "Lower")}: $${"%,.2f".format(indicators.bollingerLower)}", color = SentinelBullGreen, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
      Text("${tr(lang, "Сред", "Mid")}: $${"%,.2f".format(indicators.bollingerMiddle)}", color = SentinelTextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
      Text("${tr(lang, "Верх", "Upper")}: $${"%,.2f".format(indicators.bollingerUpper)}", color = SentinelBearRed, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
    }
  }
}

@Composable
private fun VolatilityAndPivotsCard(indicators: MarketIndicators, lang: AppLanguage) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      IndicatorStatCard(
        title = tr(lang, "ATR 14 (Диапазон)", "ATR 14 (Range)"),
        value = "$${"%.2f".format(indicators.atr14)}",
        color = SentinelTextPrimary,
        modifier = Modifier.weight(1f)
      )
      IndicatorStatCard(
        title = tr(lang, "Год. волатильн.", "Ann. Volatility"),
        value = "${"%.1f".format(indicators.volatilityAnnualizedPct)}%",
        color = SentinelGold,
        modifier = Modifier.weight(1f)
      )
      IndicatorStatCard(
        title = "VWAP",
        value = "$${"%,.2f".format(indicators.vwap)}",
        color = SentinelCyan,
        modifier = Modifier.weight(1f)
      )
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(SentinelSurfaceVariant.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
        .padding(horizontal = 10.dp, vertical = 7.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(tr(lang, "Поддержка (S1): ", "Support (S1): "), color = SentinelTextMuted, fontSize = 10.sp)
        Text("$${"%,.2f".format(indicators.support1)}", color = SentinelBullGreen, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(tr(lang, "Пивот: ", "Pivot: "), color = SentinelTextMuted, fontSize = 10.sp)
        Text("$${"%,.2f".format(indicators.pivotPoint)}", color = SentinelTextPrimary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(tr(lang, "Сопротивл. (R1): ", "Resist (R1): "), color = SentinelTextMuted, fontSize = 10.sp)
        Text("$${"%,.2f".format(indicators.resistance1)}", color = SentinelBearRed, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
      }
    }
  }
}

@Composable
private fun IndicatorStatCard(
  title: String,
  value: String,
  color: Color,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .background(SentinelSurfaceCard.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
      .padding(8.dp)
  ) {
    Column {
      Text(title, color = SentinelTextMuted, fontSize = 9.sp)
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        value,
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Monospace
      )
    }
  }
}
