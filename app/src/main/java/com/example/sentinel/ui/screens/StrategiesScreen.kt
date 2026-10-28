package com.example.sentinel.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sentinel.domain.model.Strategy
import com.example.sentinel.domain.model.StrategyType
import com.example.sentinel.ui.LocalAppLanguage
import com.example.sentinel.ui.SentinelStrings
import com.example.sentinel.ui.SentinelStrings.tr
import com.example.sentinel.ui.SentinelViewModel
import com.example.ui.theme.SentinelBearRed
import com.example.ui.theme.SentinelBullGreen
import com.example.ui.theme.SentinelCyan
import com.example.ui.theme.SentinelGold
import com.example.ui.theme.SentinelSurfaceCard
import com.example.ui.theme.SentinelSurfaceVariant
import com.example.ui.theme.SentinelTextMuted
import com.example.ui.theme.SentinelTextPrimary
import com.example.ui.theme.SentinelTextSecondary
import java.util.UUID

@Composable
fun StrategiesScreen(
  viewModel: SentinelViewModel
) {
  val lang = LocalAppLanguage.current
  val strategies by viewModel.strategies.collectAsState()
  var showCreateDialog by remember { mutableStateOf(false) }

  val activeCount = strategies.count { it.active }
  val totalPnl = strategies.sumOf { it.realizedPnl }
  val totalExecs = strategies.sumOf { it.totalExecutions }
  val totalWins = strategies.sumOf { it.winCount }
  val winRate = if (totalExecs > 0) (totalWins.toDouble() / totalExecs) * 100.0 else 0.0

  Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      item {
        // Quantitative Strategies Summary Dashboard Card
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
                Text(tr(lang, "Лаборатория алго-стратегий", "Algorithmic Strategy Lab"), color = SentinelTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(tr(lang, "Автоматические генераторы торговых сигналов", "Real-time automated signal dispatchers"), color = SentinelTextMuted, fontSize = 11.sp)
              }
              Box(
                modifier = Modifier
                  .background(SentinelCyan.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                  .padding(horizontal = 8.dp, vertical = 4.dp)
              ) {
                Text("$activeCount / ${strategies.size} ${tr(lang, "Активно", "Active")}", color = SentinelCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
              }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column {
                Text(tr(lang, "Реализованный PnL", "Realized PnL"), color = SentinelTextMuted, fontSize = 11.sp)
                Text(
                  "$${"%,.2f".format(totalPnl)}",
                  color = if (totalPnl >= 0) SentinelBullGreen else SentinelBearRed,
                  fontSize = 15.sp,
                  fontWeight = FontWeight.Bold,
                  fontFamily = FontFamily.Monospace
                )
              }
              Column {
                Text(tr(lang, "Доля побед", "Win Rate"), color = SentinelTextMuted, fontSize = 11.sp)
                Text(
                  "${"%.1f".format(winRate)}%",
                  color = SentinelGold,
                  fontSize = 15.sp,
                  fontWeight = FontWeight.Bold,
                  fontFamily = FontFamily.Monospace
                )
              }
              Column {
                Text(tr(lang, "Исполнений", "Executions"), color = SentinelTextMuted, fontSize = 11.sp)
                Text(
                  "$totalExecs ${tr(lang, "сделок", "trades")}",
                  color = SentinelTextPrimary,
                  fontSize = 15.sp,
                  fontWeight = FontWeight.Bold,
                  fontFamily = FontFamily.Monospace
                )
              }
            }
          }
        }
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(tr(lang, "Развёрнутые стратегии", "Deployed Strategies"), color = SentinelTextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
          TextButton(onClick = { showCreateDialog = true }) {
            Icon(Icons.Default.Add, contentDescription = null, tint = SentinelCyan, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(tr(lang, "Создать бота", "Create Bot"), color = SentinelCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
          }
        }
      }

      items(strategies, key = { it.id }) { strategy ->
        StrategyCard(
          strategy = strategy,
          onToggleActive = { viewModel.toggleStrategy(strategy.id) },
          onDelete = { viewModel.deleteStrategy(strategy.id) }
        )
      }

      item {
        Spacer(modifier = Modifier.height(72.dp))
      }
    }

    // Floating Action Button
    FloatingActionButton(
      onClick = { showCreateDialog = true },
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(20.dp)
        .testTag("add_strategy_fab"),
      containerColor = SentinelCyan,
      contentColor = Color.Black
    ) {
      Icon(Icons.Default.Add, contentDescription = tr(lang, "Добавить стратегию", "Add Strategy"))
    }
  }

  if (showCreateDialog) {
    CreateStrategyDialog(
      onDismiss = { showCreateDialog = false },
      onSave = { newStrat ->
        viewModel.saveStrategy(newStrat)
        showCreateDialog = false
      }
    )
  }
}

@Composable
fun StrategyCard(
  strategy: Strategy,
  onToggleActive: () -> Unit,
  onDelete: () -> Unit
) {
  val lang = LocalAppLanguage.current
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("strategy_card_${strategy.id}"),
    shape = RoundedCornerShape(16.dp),
    color = SentinelSurfaceCard
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              SentinelStrings.strategyName(lang, strategy.id, strategy.name),
              color = SentinelTextPrimary,
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
              modifier = Modifier
                .background(SentinelSurfaceVariant, RoundedCornerShape(4.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
              Text(
                strategy.symbol,
                color = SentinelCyan,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }
          Text(
            SentinelStrings.strategyDescription(lang, strategy.id, strategy.description),
            color = SentinelTextMuted,
            fontSize = 11.sp,
            maxLines = 2
          )
        }

        // Active Toggle Switch
        Switch(
          checked = strategy.active,
          onCheckedChange = { onToggleActive() },
          modifier = Modifier.testTag("toggle_${strategy.id}"),
          colors = SwitchDefaults.colors(
            checkedThumbColor = Color.Black,
            checkedTrackColor = SentinelCyan,
            uncheckedThumbColor = SentinelTextMuted,
            uncheckedTrackColor = SentinelSurfaceVariant
          )
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Signal Pill & Parameter Highlights
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Last Signal
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(tr(lang, "Сигнал: ", "Signal: "), color = SentinelTextMuted, fontSize = 11.sp)
          val sigColor = when (strategy.lastSignal) {
            "BUY" -> SentinelBullGreen
            "SELL" -> SentinelBearRed
            else -> SentinelGold
          }
          Box(
            modifier = Modifier
              .background(sigColor.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
              .padding(horizontal = 8.dp, vertical = 2.dp)
          ) {
            Text(
              SentinelStrings.consensusSignal(lang, strategy.lastSignal),
              color = sigColor,
              fontSize = 11.sp,
              fontWeight = FontWeight.ExtraBold
            )
          }
        }

        // Leverage tag
        Text(
          "${tr(lang, "Плечо", "Lev")}: ${strategy.leverage}x | ${tr(lang, "Доля", "Pos")}: ${"%.0f".format(strategy.positionSizePct)}%",
          color = SentinelTextSecondary,
          fontSize = 11.sp,
          fontFamily = FontFamily.Monospace
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Performance Row & Delete action
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
          Text(
            "PnL: $${"%,.2f".format(strategy.realizedPnl)}",
            color = if (strategy.realizedPnl >= 0) SentinelBullGreen else SentinelBearRed,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
          )
          Text(
            "${tr(lang, "Сделки", "Trades")}: ${strategy.totalExecutions}",
            color = SentinelTextMuted,
            fontSize = 12.sp
          )
          Text(
            "TP/SL: +${strategy.takeProfitPct}% / -${strategy.stopLossPct}%",
            color = SentinelTextMuted,
            fontSize = 11.sp
          )
        }

        IconButton(
          onClick = onDelete,
          modifier = Modifier.size(24.dp)
        ) {
          Icon(Icons.Default.Delete, contentDescription = tr(lang, "Удалить", "Delete"), tint = SentinelTextMuted, modifier = Modifier.size(16.dp))
        }
      }
    }
  }
}

@Composable
fun CreateStrategyDialog(
  onDismiss: () -> Unit,
  onSave: (Strategy) -> Unit
) {
  val lang = LocalAppLanguage.current
  var name by remember { mutableStateOf("") }
  var description by remember { mutableStateOf("") }
  var selectedType by remember { mutableStateOf(StrategyType.MOMENTUM_TREND) }
  var symbol by remember { mutableStateOf("BTC/USDT") }
  var leverage by remember { mutableIntStateOf(3) }
  var stopLossPct by remember { mutableDoubleStateOf(2.5) }
  var takeProfitPct by remember { mutableDoubleStateOf(6.0) }
  var positionSizePct by remember { mutableDoubleStateOf(10.0) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(tr(lang, "Настройка квантовой стратегии", "Configure Quantitative Strategy"), color = SentinelTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text(tr(lang, "Название стратегии", "Strategy Name")) },
          placeholder = { Text(tr(lang, "напр., Охотник за волатильностью", "e.g. Volatility Surge Hunter")) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("strategy_name_input"),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = SentinelCyan,
            unfocusedBorderColor = SentinelSurfaceVariant
          )
        )

        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text(tr(lang, "Краткое описание", "Short Description")) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = SentinelCyan,
            unfocusedBorderColor = SentinelSurfaceVariant
          )
        )

        // Type selection
        Column {
          Text("${tr(lang, "Тип модели", "Model Type")}: ${SentinelStrings.strategyTypeLabel(lang, selectedType)}", color = SentinelTextMuted, fontSize = 11.sp)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            listOf(StrategyType.MOMENTUM_TREND, StrategyType.MEAN_REVERSION, StrategyType.GRID_TRADING).forEach { t ->
              TextButton(
                onClick = { selectedType = t },
                colors = ButtonDefaults.textButtonColors(
                  contentColor = if (selectedType == t) SentinelCyan else SentinelTextMuted
                )
              ) {
                Text(SentinelStrings.strategyTypeShort(lang, t), fontSize = 10.sp, fontWeight = FontWeight.Bold)
              }
            }
          }
        }

        // Leverage Slider
        Column {
          Text("${tr(lang, "Целевое плечо", "Target Leverage")}: ${leverage}x", color = SentinelTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
          Slider(
            value = leverage.toFloat(),
            onValueChange = { leverage = it.toInt() },
            valueRange = 1f..20f,
            steps = 18,
            colors = SliderDefaults.colors(thumbColor = SentinelCyan, activeTrackColor = SentinelCyan)
          )
        }

        // Take-Profit / Stop-Loss Sliders
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Take Profit: +${"%.1f".format(takeProfitPct)}%", color = SentinelBullGreen, fontSize = 11.sp)
            Slider(
              value = takeProfitPct.toFloat(),
              onValueChange = { takeProfitPct = it.toDouble() },
              valueRange = 1f..15f,
              colors = SliderDefaults.colors(thumbColor = SentinelBullGreen, activeTrackColor = SentinelBullGreen)
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text("Stop Loss: -${"%.1f".format(stopLossPct)}%", color = SentinelBearRed, fontSize = 11.sp)
            Slider(
              value = stopLossPct.toFloat(),
              onValueChange = { stopLossPct = it.toDouble() },
              valueRange = 0.5f..8f,
              colors = SliderDefaults.colors(thumbColor = SentinelBearRed, activeTrackColor = SentinelBearRed)
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val newStrategy = Strategy(
            id = "strat_" + UUID.randomUUID().toString().take(8),
            name = if (name.isBlank()) tr(lang, "Бот #${(10..99).random()}", "Custom Bot #${(10..99).random()}") else name,
            description = if (description.isBlank()) tr(lang, "Автоматический алгоритмический бот.", "Automated mathematical algorithmic bot.") else description,
            type = selectedType,
            active = true,
            symbol = symbol,
            fastPeriod = 12,
            slowPeriod = 26,
            rsiThreshold = 30,
            stopLossPct = stopLossPct,
            takeProfitPct = takeProfitPct,
            leverage = leverage,
            positionSizePct = positionSizePct
          )
          onSave(newStrategy)
        },
        colors = ButtonDefaults.buttonColors(containerColor = SentinelCyan),
        modifier = Modifier.testTag("save_strategy_btn")
      ) {
        Text(tr(lang, "Запустить стратегию", "Deploy Strategy"), color = Color.Black, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(tr(lang, "Отмена", "Cancel"), color = SentinelTextMuted)
      }
    },
    containerColor = SentinelSurfaceCard
  )
}
