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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sentinel.domain.model.Order
import com.example.sentinel.domain.model.OrderSide
import com.example.sentinel.domain.model.OrderType
import com.example.sentinel.domain.model.Position
import com.example.sentinel.domain.model.TradeLog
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TradingScreen(
  viewModel: SentinelViewModel
) {
  val lang = LocalAppLanguage.current
  val selectedSym by viewModel.selectedSymbol.collectAsState()
  val tickers by viewModel.marketTickers.collectAsState()
  val positions by viewModel.positions.collectAsState()
  val activeOrders by viewModel.activeOrders.collectAsState()
  val dbTrades by viewModel.dbTrades.collectAsState()
  val portfolio by viewModel.portfolio.collectAsState()

  val currentTicker = tickers.firstOrNull { it.symbol == selectedSym } ?: tickers.first()

  var selectedSide by remember { mutableStateOf(OrderSide.BUY) }
  var selectedType by remember { mutableStateOf(OrderType.MARKET) }
  var priceInput by remember(currentTicker.price) { mutableStateOf("%.2f".format(currentTicker.price)) }
  var quantityInput by remember { mutableStateOf("0.5") }
  var leverage by remember { mutableIntStateOf(3) }

  val targetPrice = priceInput.toDoubleOrNull() ?: currentTicker.price
  val targetQty = quantityInput.toDoubleOrNull() ?: 0.0
  val requiredMargin = if (leverage > 0) (targetPrice * targetQty) / leverage else 0.0
  val estLiquidationPrice = if (selectedSide == OrderSide.BUY) {
    targetPrice * (1.0 - (0.9 / leverage))
  } else {
    targetPrice * (1.0 + (0.9 / leverage))
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // Order Entry Terminal Card
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SentinelSurfaceCard
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          // Symbol & Live Price Header
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(selectedSym, color = SentinelTextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
              Text("${tr(lang, "Цена маркировки", "Mark Price")}: $${"%,.2f".format(currentTicker.price)}", color = SentinelCyan, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(tr(lang, "Доступная маржа", "Available Margin"), color = SentinelTextMuted, fontSize = 10.sp)
              Text("$${"%,.2f".format(portfolio.availableMargin)}", color = SentinelTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Buy / Sell Selector Tabs
          TabRow(
            selectedTabIndex = if (selectedSide == OrderSide.BUY) 0 else 1,
            containerColor = SentinelSurfaceVariant,
            contentColor = SentinelTextPrimary,
            indicator = { tabPositions ->
              TabRowDefaults.SecondaryIndicator(
                modifier = Modifier.tabIndicatorOffset(tabPositions[if (selectedSide == OrderSide.BUY) 0 else 1]),
                color = if (selectedSide == OrderSide.BUY) SentinelBullGreen else SentinelBearRed
              )
            }
          ) {
            Tab(
              selected = selectedSide == OrderSide.BUY,
              onClick = { selectedSide = OrderSide.BUY },
              text = { Text(tr(lang, "ЛОНГ (ПОКУПКА)", "LONG (BUY)"), fontWeight = FontWeight.Bold, color = if (selectedSide == OrderSide.BUY) SentinelBullGreen else SentinelTextMuted) },
              modifier = Modifier.testTag("tab_long")
            )
            Tab(
              selected = selectedSide == OrderSide.SELL,
              onClick = { selectedSide = OrderSide.SELL },
              text = { Text(tr(lang, "ШОРТ (ПРОДАЖА)", "SHORT (SELL)"), fontWeight = FontWeight.Bold, color = if (selectedSide == OrderSide.SELL) SentinelBearRed else SentinelTextMuted) },
              modifier = Modifier.testTag("tab_short")
            )
          }

          Spacer(modifier = Modifier.height(12.dp))

          // Order Type Chips: Market vs Limit
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(OrderType.MARKET, OrderType.LIMIT, OrderType.STOP_LOSS).forEach { type ->
              FilterChip(
                selected = selectedType == type,
                onClick = { selectedType = type },
                label = { Text(SentinelStrings.orderTypeLabel(lang, type), fontSize = 11.sp, fontWeight = FontWeight.Bold) },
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

          // Price Field (Editable if Limit or Stop)
          if (selectedType != OrderType.MARKET) {
            OutlinedTextField(
              value = priceInput,
              onValueChange = { priceInput = it },
              label = { Text(tr(lang, "Цена ордера ($)", "Order Price ($)")) },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              modifier = Modifier.fillMaxWidth().testTag("order_price_input"),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = SentinelCyan,
                unfocusedBorderColor = SentinelSurfaceVariant
              )
            )
            Spacer(modifier = Modifier.height(10.dp))
          }

          // Quantity Field
          OutlinedTextField(
            value = quantityInput,
            onValueChange = { quantityInput = it },
            label = { Text(tr(lang, "Количество (лоты / монеты)", "Quantity (Units)")) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth().testTag("order_qty_input"),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = SentinelCyan,
              unfocusedBorderColor = SentinelSurfaceVariant
            )
          )

          Spacer(modifier = Modifier.height(8.dp))

          // Preset Allocation Chips
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            listOf(25, 50, 75, 100).forEach { pct ->
              OutlinedButton(
                onClick = {
                  val avail = portfolio.availableMargin
                  val maxCollateral = avail * (pct / 100.0)
                  val orderVal = maxCollateral * leverage
                  val qty = if (currentTicker.price > 0) orderVal / currentTicker.price else 0.0
                  quantityInput = "%.3f".format(qty)
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp)
              ) {
                Text("$pct%", fontSize = 10.sp, color = SentinelTextSecondary)
              }
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          // Leverage Slider
          Column {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(tr(lang, "Кредитное плечо", "Leverage"), color = SentinelTextMuted, fontSize = 11.sp)
              Text("${leverage}x", color = SentinelCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            }
            Slider(
              value = leverage.toFloat(),
              onValueChange = { leverage = it.toInt() },
              valueRange = 1f..20f,
              steps = 18,
              colors = SliderDefaults.colors(
                thumbColor = SentinelCyan,
                activeTrackColor = SentinelCyan,
                inactiveTrackColor = SentinelSurfaceVariant
              )
            )
          }

          Spacer(modifier = Modifier.height(8.dp))

          // Execution Previews (Margin, Fee, Liquidation)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column {
              Text(tr(lang, "Требуемая маржа", "Required Margin"), color = SentinelTextMuted, fontSize = 10.sp)
              Text("$${"%.2f".format(requiredMargin)}", color = SentinelTextPrimary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
            Column {
              Text(tr(lang, "Расч. цена ликв.", "Est. Liq Price"), color = SentinelTextMuted, fontSize = 10.sp)
              Text("$${"%.2f".format(estLiquidationPrice)}", color = SentinelGold, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(tr(lang, "Комиссия (0.06%)", "Fee (0.06%)"), color = SentinelTextMuted, fontSize = 10.sp)
              Text("$${"%.2f".format(targetPrice * targetQty * 0.0006)}", color = SentinelTextPrimary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Submit Button
          val isBuy = selectedSide == OrderSide.BUY
          Button(
            onClick = {
              viewModel.submitOrder(
                side = selectedSide,
                type = selectedType,
                price = targetPrice,
                quantity = targetQty,
                leverage = leverage
              )
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("submit_order_button"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = if (isBuy) SentinelBullGreen else SentinelBearRed
            )
          ) {
            Text(
              if (isBuy) tr(lang, "РАЗМЕСТИТЬ ЛОНГ ОРДЕР", "PLACE LONG BUY ORDER") else tr(lang, "РАЗМЕСТИТЬ ШОРТ ОРДЕР", "PLACE SHORT SELL ORDER"),
              color = if (isBuy) Color.Black else Color.White,
              fontWeight = FontWeight.Bold,
              fontSize = 13.sp
            )
          }
        }
      }
    }

    // Open Positions Section
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text("${tr(lang, "Открытые позиции", "Open Positions")} (${positions.size})", color = SentinelTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
      }
    }

    if (positions.isEmpty()) {
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
          color = SentinelSurfaceCard
        ) {
          Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(
              tr(lang, "Нет активных позиций. Откройте сделку или запустите ботов.", "No active positions. Open a trade or enable strategy bots."),
              color = SentinelTextMuted,
              fontSize = 12.sp
            )
          }
        }
      }
    } else {
      items(positions, key = { it.id }) { pos ->
        PositionCard(
          position = pos,
          onClose = { viewModel.closePosition(pos.id) }
        )
      }
    }

    // Active Pending Orders
    if (activeOrders.isNotEmpty()) {
      item {
        Text("${tr(lang, "Активные лимитные ордера", "Pending Limit Orders")} (${activeOrders.size})", color = SentinelTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
      }
      items(activeOrders, key = { it.id }) { ord ->
        ActiveOrderCard(order = ord, onCancel = { viewModel.cancelOrder(ord.id) })
      }
    }

    // Trade Blotter / Closed Trades
    item {
      Text(tr(lang, "Журнал исполненных сделок", "Execution Trade Blotter"), color = SentinelTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }

    if (dbTrades.isEmpty()) {
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
          color = SentinelSurfaceCard
        ) {
          Box(modifier = Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
            Text(tr(lang, "Журнал сделок пуст.", "Trade blotter is clean."), color = SentinelTextMuted, fontSize = 12.sp)
          }
        }
      }
    } else {
      items(dbTrades.take(15), key = { it.id }) { trade ->
        TradeLogCard(trade = trade)
      }
    }

    item {
      Spacer(modifier = Modifier.height(24.dp))
    }
  }
}

@Composable
fun PositionCard(
  position: Position,
  onClose: () -> Unit
) {
  val lang = LocalAppLanguage.current
  val isLong = position.side == OrderSide.BUY
  val isProfitable = position.unrealizedPnl >= 0

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("pos_card_${position.id}"),
    shape = RoundedCornerShape(14.dp),
    color = SentinelSurfaceCard
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .background(
                if (isLong) SentinelBullGreen.copy(alpha = 0.15f) else SentinelBearRed.copy(alpha = 0.15f),
                RoundedCornerShape(6.dp)
              )
              .padding(horizontal = 6.dp, vertical = 2.dp)
          ) {
            Text(
              if (isLong) tr(lang, "ЛОНГ", "LONG") else tr(lang, "ШОРТ", "SHORT"),
              color = if (isLong) SentinelBullGreen else SentinelBearRed,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 11.sp
            )
          }
          Spacer(modifier = Modifier.width(8.dp))
          Text(position.symbol, color = SentinelTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
          Spacer(modifier = Modifier.width(6.dp))
          Text("${position.leverage}x", color = SentinelTextMuted, fontSize = 11.sp)
        }

        // PnL Highlight
        Column(horizontalAlignment = Alignment.End) {
          Text(
            "${if (isProfitable) "+" else ""}$${"%,.2f".format(position.unrealizedPnl)}",
            color = if (isProfitable) SentinelBullGreen else SentinelBearRed,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.sp,
            fontFamily = FontFamily.Monospace
          )
          Text(
            "${if (isProfitable) "+" else ""}${"%.2f".format(position.unrealizedPnlPercent)}%",
            color = if (isProfitable) SentinelBullGreen else SentinelBearRed,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Stats row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column {
          Text(tr(lang, "Объём", "Size"), color = SentinelTextMuted, fontSize = 10.sp)
          Text("${"%.3f".format(position.quantity)}", color = SentinelTextSecondary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        }
        Column {
          Text(tr(lang, "Цена входа", "Entry Price"), color = SentinelTextMuted, fontSize = 10.sp)
          Text("$${"%,.2f".format(position.entryPrice)}", color = SentinelTextSecondary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        }
        Column {
          Text(tr(lang, "Текущая цена", "Mark Price"), color = SentinelTextMuted, fontSize = 10.sp)
          Text("$${"%,.2f".format(position.currentPrice)}", color = SentinelTextSecondary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        }
        Column(horizontalAlignment = Alignment.End) {
          Text(tr(lang, "Цена ликв.", "Liq. Price"), color = SentinelTextMuted, fontSize = 10.sp)
          Text("$${"%,.2f".format(position.liquidationPrice)}", color = SentinelGold, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Button(
        onClick = onClose,
        modifier = Modifier
          .fillMaxWidth()
          .height(36.dp)
          .testTag("close_pos_btn_${position.id}"),
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(containerColor = SentinelSurfaceVariant)
      ) {
        Text(tr(lang, "Закрыть по рынку", "Market Close Position"), color = SentinelTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
fun ActiveOrderCard(
  order: Order,
  onCancel: () -> Unit
) {
  val lang = LocalAppLanguage.current
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(12.dp),
    color = SentinelSurfaceCard
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            SentinelStrings.orderSideLabel(lang, order.side),
            color = if (order.side == OrderSide.BUY) SentinelBullGreen else SentinelBearRed,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(order.symbol, color = SentinelTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
          Spacer(modifier = Modifier.width(6.dp))
          Text(SentinelStrings.orderTypeLabel(lang, order.type), color = SentinelTextMuted, fontSize = 10.sp)
        }
        Text(
          "${tr(lang, "Цена", "Price")}: $${"%.2f".format(order.price)} | ${tr(lang, "Кол-во", "Qty")}: ${"%.3f".format(order.quantity)}",
          color = SentinelTextSecondary,
          fontSize = 11.sp,
          fontFamily = FontFamily.Monospace
        )
      }

      IconButton(onClick = onCancel, modifier = Modifier.size(28.dp)) {
        Icon(Icons.Default.Close, contentDescription = tr(lang, "Отменить", "Cancel"), tint = SentinelBearRed, modifier = Modifier.size(16.dp))
      }
    }
  }
}

@Composable
fun TradeLogCard(trade: TradeLog) {
  val lang = LocalAppLanguage.current
  val isProfit = trade.pnl >= 0
  val dateFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
  val timeStr = dateFormat.format(Date(trade.timestamp))

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(10.dp),
    color = SentinelSurfaceCard
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(trade.symbol, color = SentinelTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
          Spacer(modifier = Modifier.width(6.dp))
          Text(SentinelStrings.tradeReason(lang, trade.reason), color = SentinelTextMuted, fontSize = 10.sp)
        }
        Text(
          "${tr(lang, "Вход", "Entry")} $${"%.2f".format(trade.entryPrice)} -> ${tr(lang, "Выход", "Exit")} $${"%.2f".format(trade.exitPrice)} | ${tr(lang, "Ком.", "Fee")} $${"%.2f".format(trade.fee)}",
          color = SentinelTextSecondary,
          fontSize = 10.sp,
          fontFamily = FontFamily.Monospace
        )
      }

      Column(horizontalAlignment = Alignment.End) {
        Text(
          "${if (isProfit) "+" else ""}$${"%.2f".format(trade.pnl)}",
          color = if (isProfit) SentinelBullGreen else SentinelBearRed,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
          fontFamily = FontFamily.Monospace
        )
        Text(timeStr, color = SentinelTextMuted, fontSize = 9.sp)
      }
    }
  }
}
