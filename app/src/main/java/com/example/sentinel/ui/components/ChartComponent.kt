package com.example.sentinel.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sentinel.domain.model.Candle
import com.example.sentinel.domain.model.MarketIndicators
import com.example.sentinel.ui.LocalAppLanguage
import com.example.sentinel.ui.SentinelStrings.tr
import com.example.ui.theme.SentinelBearRed
import com.example.ui.theme.SentinelBullGreen
import com.example.ui.theme.SentinelCyan
import com.example.ui.theme.SentinelGold
import com.example.ui.theme.SentinelGridLine
import com.example.ui.theme.SentinelIndicatorMaFast
import com.example.ui.theme.SentinelPurple
import com.example.ui.theme.SentinelSurfaceCard
import com.example.ui.theme.SentinelSurfaceVariant
import com.example.ui.theme.SentinelTextMuted
import com.example.ui.theme.SentinelTextPrimary
import com.example.ui.theme.SentinelTextSecondary
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun InteractiveChart(
  candles: List<Candle>,
  indicators: MarketIndicators? = null,
  selectedInterval: String = "1h",
  onIntervalChange: (String) -> Unit = {},
  modifier: Modifier = Modifier
) {
  val lang = LocalAppLanguage.current
  var isCandleMode by remember { mutableStateOf(true) }
  var showEmaOverlay by remember { mutableStateOf(true) }
  var showBollingerOverlay by remember { mutableStateOf(true) }
  var showPivotLevels by remember { mutableStateOf(false) }
  var inspectedIndex by remember(candles) { mutableStateOf<Int?>(null) }

  val displayCandles = remember(candles) { candles.takeLast(40) }
  val activeCandleIndex = inspectedIndex?.coerceIn(0, (displayCandles.size - 1).coerceAtLeast(0))
  val inspectedCandle = activeCandleIndex?.let { displayCandles.getOrNull(it) } ?: displayCandles.lastOrNull()

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("interactive_chart_card"),
    shape = RoundedCornerShape(16.dp),
    color = SentinelSurfaceCard
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      // 1. Header controls: Historical Timeframes (fetched via Retrofit) & Chart Mode toggle
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          modifier = Modifier
            .weight(1f)
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          listOf("1M", "5M", "15M", "1H", "4H", "1D").forEach { tf ->
            val isSelected = selectedInterval.equals(tf, ignoreCase = true)
            FilterChip(
              selected = isSelected,
              onClick = {
                inspectedIndex = null
                onIntervalChange(tf.lowercase())
              },
              label = { Text(tf, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
              modifier = Modifier.testTag("tf_$tf"),
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = SentinelCyan.copy(alpha = 0.2f),
                selectedLabelColor = SentinelCyan,
                containerColor = Color.Transparent,
                labelColor = SentinelTextMuted
              )
            )
          }
        }

        Spacer(modifier = Modifier.width(6.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          FilterChip(
            selected = isCandleMode,
            onClick = { isCandleMode = true },
            label = {
              Icon(
                Icons.Default.CandlestickChart,
                contentDescription = tr(lang, "Свечи", "Candles"),
                tint = if (isCandleMode) SentinelCyan else SentinelTextMuted,
                modifier = Modifier.size(16.dp)
              )
            },
            modifier = Modifier.testTag("chart_mode_candle"),
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = SentinelCyan.copy(alpha = 0.2f),
              containerColor = Color.Transparent
            )
          )
          FilterChip(
            selected = !isCandleMode,
            onClick = { isCandleMode = false },
            label = {
              Icon(
                Icons.Default.ShowChart,
                contentDescription = tr(lang, "Линия", "Line"),
                tint = if (!isCandleMode) SentinelCyan else SentinelTextMuted,
                modifier = Modifier.size(16.dp)
              )
            },
            modifier = Modifier.testTag("chart_mode_line"),
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = SentinelCyan.copy(alpha = 0.2f),
              containerColor = Color.Transparent
            )
          )
        }
      }

      // 2. Indicator Overlay Toggles (EMA 9/21, Bollinger Bands, Pivot/VWAP)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          tr(lang, "Слои:", "Overlays:"),
          color = SentinelTextMuted,
          fontSize = 10.sp,
          fontWeight = FontWeight.SemiBold
        )
        FilterChip(
          selected = showEmaOverlay,
          onClick = { showEmaOverlay = !showEmaOverlay },
          label = { Text("EMA 9/21", fontSize = 10.sp, fontWeight = FontWeight.SemiBold) },
          modifier = Modifier.testTag("overlay_ema_chip"),
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = SentinelIndicatorMaFast.copy(alpha = 0.2f),
            selectedLabelColor = SentinelIndicatorMaFast,
            containerColor = SentinelSurfaceVariant.copy(alpha = 0.5f),
            labelColor = SentinelTextMuted
          )
        )
        FilterChip(
          selected = showBollingerOverlay,
          onClick = { showBollingerOverlay = !showBollingerOverlay },
          label = { Text("BB (20, 2σ)", fontSize = 10.sp, fontWeight = FontWeight.SemiBold) },
          modifier = Modifier.testTag("overlay_bb_chip"),
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = SentinelPurple.copy(alpha = 0.2f),
            selectedLabelColor = SentinelPurple,
            containerColor = SentinelSurfaceVariant.copy(alpha = 0.5f),
            labelColor = SentinelTextMuted
          )
        )
        FilterChip(
          selected = showPivotLevels,
          onClick = { showPivotLevels = !showPivotLevels },
          label = { Text(tr(lang, "Уровни R1/S1/VWAP", "R1/S1/VWAP Levels"), fontSize = 10.sp, fontWeight = FontWeight.SemiBold) },
          modifier = Modifier.testTag("overlay_pivots_chip"),
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = SentinelGold.copy(alpha = 0.2f),
            selectedLabelColor = SentinelGold,
            containerColor = SentinelSurfaceVariant.copy(alpha = 0.5f),
            labelColor = SentinelTextMuted
          )
        )
      }

      // 3. Interactive Historical Candle & Indicator Readout Strip
      if (inspectedCandle != null) {
        val idx = activeCandleIndex ?: (displayCandles.size - 1)
        val histRsi = indicators?.rsiHistory?.getOrNull(idx)
        val histEma9 = indicators?.ema9History?.getOrNull(idx)
        val histMacd = indicators?.macdHistogramHistory?.getOrNull(idx)
        val isBull = inspectedCandle.close >= inspectedCandle.open

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(SentinelSurfaceVariant.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            "O: ${"%.1f".format(inspectedCandle.open)}  H: ${"%.1f".format(inspectedCandle.high)}  L: ${"%.1f".format(inspectedCandle.low)}  C: ${"%.1f".format(inspectedCandle.close)}",
            color = if (isBull) SentinelBullGreen else SentinelBearRed,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold
          )
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (histRsi != null) {
              Text(
                "RSI:${"%.0f".format(histRsi)}",
                color = SentinelCyan,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace
              )
            }
            if (histEma9 != null) {
              Text(
                "EMA9:${"%.0f".format(histEma9)}",
                color = SentinelGold,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace
              )
            }
            if (histMacd != null) {
              Text(
                "MACD:${if (histMacd >= 0) "+" else ""}${"%.1f".format(histMacd)}",
                color = if (histMacd >= 0) SentinelBullGreen else SentinelBearRed,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      // 4. Canvas Chart with Historical Indicator Overlays
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(235.dp)
      ) {
        if (displayCandles.isEmpty()) {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
              tr(lang, "Ожидание рыночной телеметрии...", "Awaiting market telemetry..."),
              color = SentinelTextMuted,
              fontSize = 12.sp
            )
          }
        } else {
          val bbUpperList = indicators?.bollingerUpperHistory ?: emptyList()
          val bbLowerList = indicators?.bollingerLowerHistory ?: emptyList()
          val ema9List = indicators?.ema9History ?: emptyList()
          val ema21List = indicators?.ema21History ?: emptyList()

          val rawMin = displayCandles.minOfOrNull { it.low } ?: 0.0
          val rawMax = displayCandles.maxOfOrNull { it.high } ?: 1.0
          val minPrice = if (showBollingerOverlay && bbLowerList.isNotEmpty()) {
            min(rawMin, bbLowerList.minOrNull() ?: rawMin)
          } else rawMin
          val maxPrice = if (showBollingerOverlay && bbUpperList.isNotEmpty()) {
            max(rawMax, bbUpperList.maxOrNull() ?: rawMax)
          } else rawMax
          val priceRange = (maxPrice - minPrice).coerceAtLeast(0.0001)

          Canvas(
            modifier = Modifier
              .fillMaxSize()
              .pointerInput(displayCandles.size) {
                detectTapGestures { offset ->
                  if (displayCandles.isNotEmpty() && size.width > 0) {
                    val step = size.width.toFloat() / displayCandles.size
                    val tapped = (offset.x / step).toInt().coerceIn(0, displayCandles.size - 1)
                    inspectedIndex = if (inspectedIndex == tapped) null else tapped
                  }
                }
              }
          ) {
            val w = size.width
            val h = size.height
            val chartH = h * 0.78f
            val volumeH = h * 0.20f

            fun priceToY(p: Double): Float {
              return (chartH - ((p - minPrice) / priceRange * chartH)).toFloat().coerceIn(0f, chartH)
            }

            // Draw horizontal grid lines
            val gridSteps = 4
            for (i in 0..gridSteps) {
              val y = chartH * (i.toFloat() / gridSteps)
              drawLine(
                color = SentinelGridLine,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1f
              )
            }

            val stepX = w / displayCandles.size.coerceAtLeast(1)
            val candleWidth = (stepX * 0.65f).coerceAtLeast(2f)

            // Optional Bollinger Bands (20, 2σ) historical channel overlay
            if (showBollingerOverlay && bbUpperList.size == displayCandles.size && bbLowerList.size == displayCandles.size) {
              val upperPath = Path()
              val lowerPath = Path()
              val bandFillPath = Path()

              for (i in displayCandles.indices) {
                val x = i * stepX + stepX / 2f
                val uY = priceToY(bbUpperList[i])
                val lY = priceToY(bbLowerList[i])
                if (i == 0) {
                  upperPath.moveTo(x, uY)
                  lowerPath.moveTo(x, lY)
                  bandFillPath.moveTo(x, uY)
                } else {
                  upperPath.lineTo(x, uY)
                  lowerPath.lineTo(x, lY)
                  bandFillPath.lineTo(x, uY)
                }
              }
              for (i in displayCandles.indices.reversed()) {
                val x = i * stepX + stepX / 2f
                val lY = priceToY(bbLowerList[i])
                bandFillPath.lineTo(x, lY)
              }
              bandFillPath.close()

              drawPath(
                path = bandFillPath,
                color = SentinelPurple.copy(alpha = 0.10f)
              )
              drawPath(
                path = upperPath,
                color = SentinelPurple.copy(alpha = 0.65f),
                style = Stroke(width = 1.3f)
              )
              drawPath(
                path = lowerPath,
                color = SentinelPurple.copy(alpha = 0.65f),
                style = Stroke(width = 1.3f)
              )
            }

            if (isCandleMode) {
              // Candlestick rendering
              val maxVol = displayCandles.maxOfOrNull { it.volume } ?: 1.0
              displayCandles.forEachIndexed { i, c ->
                val x = i * stepX + stepX / 2f
                val openY = priceToY(c.open)
                val closeY = priceToY(c.close)
                val highY = priceToY(c.high)
                val lowY = priceToY(c.low)

                val isUp = c.close >= c.open
                val color = if (isUp) SentinelBullGreen else SentinelBearRed

                drawLine(
                  color = color,
                  start = Offset(x, highY),
                  end = Offset(x, lowY),
                  strokeWidth = 1.5f
                )

                val topY = min(openY, closeY)
                val bodyHeight = max(abs(closeY - openY), 2f)
                drawRect(
                  color = color,
                  topLeft = Offset(x - candleWidth / 2f, topY),
                  size = Size(candleWidth, bodyHeight)
                )

                val volBarH = (c.volume / maxVol * volumeH).toFloat().coerceAtLeast(2f)
                drawRect(
                  color = color.copy(alpha = 0.35f),
                  topLeft = Offset(x - candleWidth / 2f, h - volBarH),
                  size = Size(candleWidth, volBarH)
                )
              }
            } else {
              // Area & Line rendering
              val linePath = Path()
              val areaPath = Path()

              areaPath.moveTo(0f, chartH)

              displayCandles.forEachIndexed { i, c ->
                val x = i * stepX + stepX / 2f
                val y = priceToY(c.close)
                if (i == 0) {
                  linePath.moveTo(x, y)
                  areaPath.lineTo(x, y)
                } else {
                  linePath.lineTo(x, y)
                  areaPath.lineTo(x, y)
                }
              }

              val lastX = (displayCandles.size - 1) * stepX + stepX / 2f
              areaPath.lineTo(lastX, chartH)
              areaPath.close()

              drawPath(
                path = areaPath,
                brush = Brush.verticalGradient(
                  colors = listOf(SentinelCyan.copy(alpha = 0.35f), Color.Transparent),
                  startY = 0f,
                  endY = chartH
                )
              )

              drawPath(
                path = linePath,
                color = SentinelCyan,
                style = Stroke(width = 2.5f, cap = StrokeCap.Round)
              )
            }

            // Historical EMA 9 & EMA 21 Overlay Lines
            if (showEmaOverlay) {
              if (ema9List.size == displayCandles.size) {
                val ema9Path = Path()
                ema9List.forEachIndexed { i, v ->
                  val x = i * stepX + stepX / 2f
                  val y = priceToY(v)
                  if (i == 0) ema9Path.moveTo(x, y) else ema9Path.lineTo(x, y)
                }
                drawPath(
                  path = ema9Path,
                  color = SentinelIndicatorMaFast,
                  style = Stroke(width = 1.8f)
                )
              }
              if (ema21List.size == displayCandles.size) {
                val ema21Path = Path()
                ema21List.forEachIndexed { i, v ->
                  val x = i * stepX + stepX / 2f
                  val y = priceToY(v)
                  if (i == 0) ema21Path.moveTo(x, y) else ema21Path.lineTo(x, y)
                }
                drawPath(
                  path = ema21Path,
                  color = SentinelGold,
                  style = Stroke(width = 1.6f)
                )
              }
            }

            // Optional Pivot / Resistance / Support / VWAP Horizontal Lines
            if (showPivotLevels && indicators != null) {
              val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
              val r1Y = priceToY(indicators.resistance1)
              val s1Y = priceToY(indicators.support1)
              val vwapY = priceToY(indicators.vwap)

              drawLine(
                color = SentinelBearRed.copy(alpha = 0.75f),
                start = Offset(0f, r1Y),
                end = Offset(w, r1Y),
                strokeWidth = 1.2f,
                pathEffect = dash
              )
              drawLine(
                color = SentinelBullGreen.copy(alpha = 0.75f),
                start = Offset(0f, s1Y),
                end = Offset(w, s1Y),
                strokeWidth = 1.2f,
                pathEffect = dash
              )
              drawLine(
                color = SentinelCyan.copy(alpha = 0.8f),
                start = Offset(0f, vwapY),
                end = Offset(w, vwapY),
                strokeWidth = 1.4f,
                pathEffect = dash
              )
            }

            // Selected / Inspected Crosshair Line
            if (activeCandleIndex != null) {
              val cx = activeCandleIndex * stepX + stepX / 2f
              drawLine(
                color = SentinelTextSecondary.copy(alpha = 0.6f),
                start = Offset(cx, 0f),
                end = Offset(cx, h),
                strokeWidth = 1.2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
              )
            }
          }

          // Price Bounds labels
          Column(
            modifier = Modifier
              .align(Alignment.TopEnd)
              .padding(end = 4.dp, top = 2.dp)
          ) {
            Text(
              "H: $${"%.2f".format(maxPrice)}",
              color = SentinelTextMuted,
              fontSize = 10.sp,
              fontWeight = FontWeight.SemiBold
            )
          }

          Column(
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .padding(end = 4.dp, bottom = 26.dp)
          ) {
            Text(
              "L: $${"%.2f".format(minPrice)}",
              color = SentinelTextMuted,
              fontSize = 10.sp,
              fontWeight = FontWeight.SemiBold
            )
          }
        }
      }

      // 5. Legend
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          LegendDot(color = SentinelIndicatorMaFast, label = "EMA 9")
          LegendDot(color = SentinelGold, label = "EMA 21")
          LegendDot(color = SentinelPurple, label = "BB (20,2)")
          LegendDot(color = SentinelBullGreen, label = tr(lang, "Объём", "Vol"))
        }

        Text(
          tr(lang, "Касание: инспектор свечей", "Tap chart to inspect"),
          color = SentinelCyan.copy(alpha = 0.85f),
          fontSize = 9.sp,
          fontWeight = FontWeight.Medium
        )
      }
    }
  }
}

@Composable
private fun LegendDot(color: Color, label: String) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(
      modifier = Modifier
        .size(8.dp)
        .background(color, RoundedCornerShape(2.dp))
    )
    Spacer(modifier = Modifier.width(4.dp))
    Text(label, color = SentinelTextMuted, fontSize = 9.sp)
  }
}
