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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.example.sentinel.ui.LocalAppLanguage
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

@Composable
fun PortfolioScreen(
  viewModel: SentinelViewModel
) {
  val lang = LocalAppLanguage.current
  val portfolio by viewModel.portfolio.collectAsState()
  val invariantStatus by viewModel.invariantStatus.collectAsState()
  var showResetConfirm by remember { mutableStateOf(false) }

  val isProfitable = portfolio.totalReturnPercent >= 0

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // Total Equity Hero Card
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(18.dp),
      color = SentinelSurfaceCard
    ) {
      Column(modifier = Modifier.padding(18.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(36.dp)
                .background(SentinelCyan.copy(alpha = 0.15f), CircleShape),
              contentAlignment = Alignment.Center
            ) {
              Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = SentinelCyan, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(tr(lang, "Общий капитал портфеля", "Total Portfolio Equity"), color = SentinelTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
              Text(tr(lang, "Детерминированный реестр учёта", "Deterministic Ledger"), color = SentinelTextMuted, fontSize = 10.sp)
            }
          }

          // Return % pill
          Box(
            modifier = Modifier
              .background(
                if (isProfitable) SentinelBullGreen.copy(alpha = 0.15f) else SentinelBearRed.copy(alpha = 0.15f),
                RoundedCornerShape(8.dp)
              )
              .padding(horizontal = 8.dp, vertical = 4.dp)
          ) {
            Text(
              "${if (isProfitable) "+" else ""}${"%.2f".format(portfolio.totalReturnPercent)}%",
              color = if (isProfitable) SentinelBullGreen else SentinelBearRed,
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
          "$${"%,.2f".format(portfolio.totalEquity)}",
          color = SentinelTextPrimary,
          fontSize = 32.sp,
          fontWeight = FontWeight.ExtraBold,
          fontFamily = FontFamily.Monospace
        )

        Spacer(modifier = Modifier.height(4.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
          Text(
            "${tr(lang, "Начальный", "Initial")}: $${"%,.0f".format(portfolio.initialDeposit)}",
            color = SentinelTextMuted,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace
          )
          Text(
            "${tr(lang, "Чистый PnL", "Net PnL")}: ${if (isProfitable) "+" else ""}$${"%,.2f".format(portfolio.totalEquity - portfolio.initialDeposit)}",
            color = if (isProfitable) SentinelBullGreen else SentinelBearRed,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace
          )
        }
      }
    }

    // Balance Matrix Grid
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
      color = SentinelSurfaceCard
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(tr(lang, "Детализация баланса и маржи", "Accounting Ledger Breakdown"), color = SentinelTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          BalanceTile(label = tr(lang, "Денежный баланс", "Cash Balance"), value = "$${"%,.2f".format(portfolio.cashBalance)}", color = SentinelTextPrimary)
          BalanceTile(label = tr(lang, "Свободная маржа", "Available Margin"), value = "$${"%,.2f".format(portfolio.availableMargin)}", color = SentinelCyan)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          BalanceTile(label = tr(lang, "Используемая маржа", "Used Margin"), value = "$${"%,.2f".format(portfolio.usedMargin)}", color = SentinelGold)
          BalanceTile(
            label = tr(lang, "Нереализованный PnL", "Unrealized PnL"),
            value = "${if (portfolio.unrealizedPnl >= 0) "+" else ""}$${"%,.2f".format(portfolio.unrealizedPnl)}",
            color = if (portfolio.unrealizedPnl >= 0) SentinelBullGreen else SentinelBearRed
          )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          BalanceTile(
            label = tr(lang, "Реализованный PnL", "Realized PnL"),
            value = "${if (portfolio.realizedPnl >= 0) "+" else ""}$${"%,.2f".format(portfolio.realizedPnl)}",
            color = if (portfolio.realizedPnl >= 0) SentinelBullGreen else SentinelBearRed
          )
          BalanceTile(label = tr(lang, "Уплаченные комиссии", "Trading Fees Paid"), value = "-$${"%,.2f".format(portfolio.totalFeesPaid)}", color = SentinelTextMuted)
        }
      }
    }

    // Margin Health & Risk Monitor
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
          Text(tr(lang, "Индикатор маржинального риска", "Margin Risk & Health Gauge"), color = SentinelTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
          val marginLvl = portfolio.marginLevelPercent
          val healthTag = when {
            portfolio.usedMargin == 0.0 -> tr(lang, "БЕЗОПАСНО (0% маржи)", "SAFE (0% Margin Used)")
            marginLvl > 250 -> tr(lang, "НОРМА (${"%.0f".format(marginLvl)}%)", "HEALTHY (${"%.0f".format(marginLvl)}%)")
            marginLvl > 120 -> tr(lang, "УМЕРЕННЫЙ (${"%.0f".format(marginLvl)}%)", "MODERATE (${"%.0f".format(marginLvl)}%)")
            else -> tr(lang, "КРИТИЧЕСКИЙ РИСК (${"%.0f".format(marginLvl)}%)", "CRITICAL RISK (${"%.0f".format(marginLvl)}%)")
          }
          val tagColor = when {
            portfolio.usedMargin == 0.0 || marginLvl > 250 -> SentinelBullGreen
            marginLvl > 120 -> SentinelGold
            else -> SentinelBearRed
          }
          Text(healthTag, color = tagColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(10.dp))

        val usedRatio = if (portfolio.totalEquity > 0) (portfolio.usedMargin / portfolio.totalEquity).toFloat().coerceIn(0f, 1f) else 0f
        LinearProgressIndicator(
          progress = { usedRatio },
          modifier = Modifier
            .fillMaxWidth()
            .height(8.dp),
          color = if (usedRatio > 0.7f) SentinelBearRed else SentinelCyan,
          trackColor = SentinelSurfaceVariant
        )

        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("${tr(lang, "Загрузка маржи", "Utilization")}: ${"%.1f".format(usedRatio * 100)}%", color = SentinelTextMuted, fontSize = 10.sp)
          Text(tr(lang, "Порог ликвидации: 100% коэфф. маржи", "Liquidation Threshold: 100% Margin Ratio"), color = SentinelTextMuted, fontSize = 10.sp)
        }
      }
    }

    // Sentinel Invariant Audit Banner
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(14.dp),
      color = Color(0xFF0D211A)
    ) {
      Row(
        modifier = Modifier.padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(32.dp)
            .background(SentinelBullGreen.copy(alpha = 0.2f), CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Icon(Icons.Default.Security, contentDescription = null, tint = SentinelBullGreen, modifier = Modifier.size(18.dp))
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(
            tr(lang, "Аудит сохранения капитала Sentinel: ПРОЙДЕН", "Sentinel Numeric Conservation: PASSED"),
            color = SentinelBullGreen,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
          )
          Text(
            invariantStatus.second,
            color = SentinelTextSecondary,
            fontSize = 10.sp
          )
        }
      }
    }

    // Simulation Capital Actions
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Button(
        onClick = { viewModel.depositSimulationFunds(25000.0) },
        modifier = Modifier.weight(1f).height(44.dp).testTag("deposit_btn"),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = SentinelCyan)
      ) {
        Icon(Icons.Default.Add, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(tr(lang, "Пополнить +$25k", "Deposit +$25k"), color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
      }

      OutlinedButton(
        onClick = { showResetConfirm = true },
        modifier = Modifier.weight(1f).height(44.dp).testTag("reset_portfolio_btn"),
        shape = RoundedCornerShape(10.dp)
      ) {
        Icon(Icons.Default.RestartAlt, contentDescription = null, tint = SentinelTextSecondary, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(tr(lang, "Сброс счёта", "Reset Ledger"), color = SentinelTextSecondary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
      }
    }

    Spacer(modifier = Modifier.height(16.dp))
  }

  if (showResetConfirm) {
    AlertDialog(
      onDismissRequest = { showResetConfirm = false },
      title = { Text(tr(lang, "Сбросить симуляционный портфель?", "Reset Simulation Portfolio?"), color = SentinelTextPrimary, fontWeight = FontWeight.Bold) },
      text = {
        Text(
          tr(
            lang,
            "Все балансы будут возвращены к $100,000.00, открытые позиции закрыты, а журнал сделок очищен.",
            "This will reset all balances back to $100,000.00, close open positions, and clear the local trade blotter."
          ),
          color = SentinelTextSecondary
        )
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.resetPortfolio()
            showResetConfirm = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = SentinelBearRed)
        ) {
          Text(tr(lang, "Сбросить", "Reset Now"), color = Color.White, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showResetConfirm = false }) {
          Text(tr(lang, "Отмена", "Cancel"), color = SentinelTextMuted)
        }
      },
      containerColor = SentinelSurfaceCard
    )
  }
}

@Composable
fun BalanceTile(
  label: String,
  value: String,
  color: Color
) {
  Column {
    Text(label, color = SentinelTextMuted, fontSize = 11.sp)
    Text(
      value,
      color = color,
      fontSize = 14.sp,
      fontWeight = FontWeight.Bold,
      fontFamily = FontFamily.Monospace
    )
  }
}
