package com.example.sentinel.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sentinel.domain.engine.MonteCarloResult
import com.example.sentinel.domain.model.BacktestResult
import com.example.sentinel.ui.LocalAppLanguage
import com.example.sentinel.ui.SentinelStrings
import com.example.sentinel.ui.SentinelStrings.tr
import com.example.sentinel.ui.SentinelViewModel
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
import kotlin.math.max
import kotlin.math.min

@Composable
fun QuantLabScreen(
  viewModel: SentinelViewModel
) {
  val lang = LocalAppLanguage.current
  val strategies by viewModel.strategies.collectAsState()
  val scenarios = viewModel.backtestScenarios
  val selectedScenarioId by viewModel.selectedScenarioId.collectAsState()
  val currentBacktest by viewModel.currentBacktest.collectAsState()
  val currentMonteCarlo by viewModel.currentMonteCarlo.collectAsState()
  val isBacktesting by viewModel.isBacktesting.collectAsState()

  var selectedStrategyId by remember(strategies) {
    mutableStateOf(strategies.firstOrNull()?.id ?: "")
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // Header Hero Card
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
            Text(tr(lang, "Квантовая лаборатория бэктестинга", "Quantitative Backtesting Lab"), color = SentinelTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(tr(lang, "Симуляция доходности и риска Монте-Карло (VaR)", "Simulate strategy returns & Monte Carlo VaR"), color = SentinelTextMuted, fontSize = 11.sp)
          }
          Icon(Icons.Default.Science, contentDescription = null, tint = SentinelCyan, modifier = Modifier.size(24.dp))
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Scenario Selector Chips
        Text(tr(lang, "Сценарий рыночного режима", "Market Regime Scenario"), color = SentinelTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          scenarios.forEach { sc ->
            FilterChip(
              selected = sc.id == selectedScenarioId,
              onClick = { viewModel.selectScenario(sc.id) },
              label = { Text(SentinelStrings.scenarioName(lang, sc.id, sc.name), fontSize = 11.sp, fontWeight = FontWeight.Bold) },
              modifier = Modifier.testTag("scenario_chip_${sc.id}"),
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = SentinelCyan.copy(alpha = 0.2f),
                selectedLabelColor = SentinelCyan,
                containerColor = SentinelSurfaceVariant,
                labelColor = SentinelTextMuted
              )
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Strategy Selector Chips
        Text(tr(lang, "Целевая стратегия", "Target Strategy"), color = SentinelTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          strategies.forEach { st ->
            FilterChip(
              selected = st.id == selectedStrategyId,
              onClick = { selectedStrategyId = st.id },
              label = { Text(SentinelStrings.strategyName(lang, st.id, st.name), fontSize = 11.sp, fontWeight = FontWeight.Bold) },
              modifier = Modifier.testTag("backtest_strat_${st.id}"),
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = SentinelPurple.copy(alpha = 0.2f),
                selectedLabelColor = SentinelPurple,
                containerColor = SentinelSurfaceVariant,
                labelColor = SentinelTextMuted
              )
            )
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
          onClick = { viewModel.runBacktest(selectedStrategyId) },
          enabled = !isBacktesting,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("run_backtest_btn"),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(containerColor = SentinelCyan)
        ) {
          if (isBacktesting) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.Black, strokeWidth = 2.dp)
            Spacer(modifier = Modifier.width(8.dp))
            Text(tr(lang, "Симуляция 160 свечей...", "Simulating 160 Bars..."), color = Color.Black, fontWeight = FontWeight.Bold)
          } else {
            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.Black, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(tr(lang, "ЗАПУСТИТЬ КВАНТОВЫЙ БЭКТЕСТ", "RUN QUANTITATIVE BACKTEST"), color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
          }
        }
      }
    }

    // Results Display
    val bt = currentBacktest
    val mc = currentMonteCarlo

    if (bt != null) {
      // Equity Curve Canvas Card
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
              Text(tr(lang, "Кривая капитала (Equity Curve)", "Backtest Equity Curve"), color = SentinelTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
              Text("${bt.strategyName} • ${SentinelStrings.scenarioName(lang, selectedScenarioId, bt.scenarioName)}", color = SentinelTextMuted, fontSize = 11.sp)
            }
            Text(
              "${if (bt.totalReturnPct >= 0) "+" else ""}${"%.2f".format(bt.totalReturnPct)}%",
              color = if (bt.totalReturnPct >= 0) SentinelBullGreen else SentinelBearRed,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 16.sp,
              fontFamily = FontFamily.Monospace
            )
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Canvas Equity Curve
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(180.dp)
          ) {
            EquityCurveCanvas(points = bt.equityCurve)
          }

          Spacer(modifier = Modifier.height(8.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text("${tr(lang, "Старт", "Initial")}: $${"%,.0f".format(bt.initialCapital)}", color = SentinelTextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            Text("${tr(lang, "Итог", "Final")}: $${"%,.2f".format(bt.finalCapital)}", color = SentinelTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
          }
        }
      }

      // Performance Metrics Grid
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SentinelSurfaceCard
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(tr(lang, "Коэффициенты эффективности", "Quantitative Performance Ratios"), color = SentinelTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            MetricTile(title = tr(lang, "Коэфф. Шарпа", "Sharpe Ratio"), value = "%.2f".format(bt.sharpeRatio), color = SentinelCyan)
            MetricTile(title = tr(lang, "Коэфф. Сортино", "Sortino Ratio"), value = "%.2f".format(bt.sortinoRatio), color = SentinelPurple)
            MetricTile(title = tr(lang, "Макс. просадка", "Max Drawdown"), value = "-${"%.2f".format(bt.maxDrawdownPct)}%", color = SentinelBearRed)
          }

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            MetricTile(title = tr(lang, "Доля побед", "Win Rate"), value = "${"%.1f".format(bt.winRatePct)}%", color = SentinelBullGreen)
            MetricTile(title = tr(lang, "Профит-фактор", "Profit Factor"), value = "%.2f".format(bt.profitFactor), color = SentinelGold)
            MetricTile(title = tr(lang, "Всего сделок", "Total Trades"), value = "${bt.totalTrades} (${bt.winningTrades}В / ${bt.losingTrades}П)", color = SentinelTextPrimary)
          }
        }
      }

      // Monte Carlo Risk Simulation
      if (mc != null) {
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
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Casino, contentDescription = null, tint = SentinelGold, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(tr(lang, "Симулятор риска Монте-Карло (50 траекторий)", "Monte Carlo 50-Path Risk Simulator"), color = SentinelTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
              }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Multi-path Canvas
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
            ) {
              MonteCarloPathsCanvas(paths = mc.simulatedPaths)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Column {
                Text("95% VaR (Value-at-Risk)", color = SentinelTextMuted, fontSize = 10.sp)
                Text("${"%.2f".format(mc.var95Pct)}%", color = SentinelBearRed, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
              }
              Column {
                Text(tr(lang, "Вероятн. прибыли", "Prob. of Profit"), color = SentinelTextMuted, fontSize = 10.sp)
                Text("${"%.1f".format(mc.probabilityOfProfitPct)}%", color = SentinelBullGreen, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
              }
              Column(horizontalAlignment = Alignment.End) {
                Text(tr(lang, "Худшая просадка", "Worst Path DD"), color = SentinelTextMuted, fontSize = 10.sp)
                Text("-${"%.1f".format(mc.worstCaseDrawdownPct)}%", color = SentinelGold, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
              }
            }
          }
        }
      }
    } else {
      // Empty prompt card
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SentinelSurfaceCard
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(32.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Icon(Icons.Default.AutoGraph, contentDescription = null, tint = SentinelCyan.copy(alpha = 0.5f), modifier = Modifier.size(48.dp))
          Spacer(modifier = Modifier.height(12.dp))
          Text(tr(lang, "Готов к симуляции", "Ready for Simulation"), color = SentinelTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            tr(
              lang,
              "Выберите исторический рыночный сценарий и стратегию для расчёта метрик доходности, кривой капитала и профиля риска Монте-Карло.",
              "Select a historical market scenario and strategy to generate backtest performance statistics, equity curves, and Monte Carlo risk profiles."
            ),
            color = SentinelTextMuted,
            fontSize = 12.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
          )
        }
      }
    }

    itemSpacer()
  }
}

@Composable
fun MetricTile(
  title: String,
  value: String,
  color: Color
) {
  Column {
    Text(title, color = SentinelTextMuted, fontSize = 10.sp)
    Text(value, color = color, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
  }
}

@Composable
fun EquityCurveCanvas(points: List<Double>) {
  if (points.isEmpty()) return

  val minVal = points.minOrNull() ?: 0.0
  val maxVal = points.maxOrNull() ?: 1.0
  val range = (maxVal - minVal).coerceAtLeast(1.0)

  Canvas(modifier = Modifier.fillMaxSize()) {
    val w = size.width
    val h = size.height

    // Grid lines
    drawLine(color = SentinelGridLine, start = Offset(0f, h * 0.5f), end = Offset(w, h * 0.5f))

    val stepX = w / (points.size - 1).coerceAtLeast(1)
    val linePath = Path()
    val areaPath = Path()

    areaPath.moveTo(0f, h)

    points.forEachIndexed { i, pt ->
      val x = i * stepX
      val y = h - ((pt - minVal) / range * h).toFloat()
      if (i == 0) {
        linePath.moveTo(x, y)
        areaPath.lineTo(x, y)
      } else {
        linePath.lineTo(x, y)
        areaPath.lineTo(x, y)
      }
    }

    areaPath.lineTo(w, h)
    areaPath.close()

    drawPath(
      path = areaPath,
      brush = Brush.verticalGradient(
        colors = listOf(SentinelCyan.copy(alpha = 0.35f), Color.Transparent),
        startY = 0f,
        endY = h
      )
    )

    drawPath(
      path = linePath,
      color = SentinelCyan,
      style = Stroke(width = 2.5f, cap = StrokeCap.Round)
    )
  }
}

@Composable
fun MonteCarloPathsCanvas(paths: List<List<Double>>) {
  if (paths.isEmpty()) return

  val allPoints = paths.flatten()
  val minVal = allPoints.minOrNull() ?: 0.0
  val maxVal = allPoints.maxOrNull() ?: 1.0
  val range = (maxVal - minVal).coerceAtLeast(1.0)

  Canvas(modifier = Modifier.fillMaxSize()) {
    val w = size.width
    val h = size.height

    paths.forEachIndexed { idx, path ->
      if (path.isNotEmpty()) {
        val stepX = w / (path.size - 1).coerceAtLeast(1)
        val p = Path()
        path.forEachIndexed { i, v ->
          val x = i * stepX
          val y = h - ((v - minVal) / range * h).toFloat()
          if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        val alpha = if (idx % 5 == 0) 0.45f else 0.15f
        drawPath(
          path = p,
          color = SentinelPurple.copy(alpha = alpha),
          style = Stroke(width = 1f)
        )
      }
    }
  }
}

@Composable
fun itemSpacer() {
  Spacer(modifier = Modifier.height(24.dp))
}
