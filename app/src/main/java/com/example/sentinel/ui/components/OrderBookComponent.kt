package com.example.sentinel.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sentinel.domain.model.OrderBook
import com.example.sentinel.ui.LocalAppLanguage
import com.example.sentinel.ui.SentinelStrings.tr
import com.example.ui.theme.SentinelBearRed
import com.example.ui.theme.SentinelBullGreen
import com.example.ui.theme.SentinelSurfaceCard
import com.example.ui.theme.SentinelSurfaceVariant
import com.example.ui.theme.SentinelTextMuted
import com.example.ui.theme.SentinelTextPrimary
import com.example.ui.theme.SentinelTextSecondary

@Composable
fun OrderBookComponent(
  orderBook: OrderBook,
  modifier: Modifier = Modifier
) {
  val lang = LocalAppLanguage.current
  val maxBidTotal = orderBook.bids.maxOfOrNull { it.total } ?: 1.0
  val maxAskTotal = orderBook.asks.maxOfOrNull { it.total } ?: 1.0
  val maxTotal = kotlin.math.max(maxBidTotal, maxAskTotal)

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = SentinelSurfaceCard
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          tr(lang, "Биржевой стакан (L2)", "L2 Order Book"),
          color = SentinelTextPrimary,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold
        )
        Text(
          "${tr(lang, "Спред", "Spread")}: $${"%.2f".format(orderBook.spread)}",
          color = SentinelTextMuted,
          fontSize = 11.sp,
          fontFamily = FontFamily.Monospace
        )
      }

      Spacer(modifier = Modifier.height(8.dp))

      // Imbalance Meter
      val bidRatio = orderBook.imbalanceRatio.toFloat().coerceIn(0f, 1f)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text("${tr(lang, "Покупка", "Bids")} ${"%.1f".format(bidRatio * 100)}%", color = SentinelBullGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Text("${tr(lang, "Продажа", "Asks")} ${"%.1f".format((1f - bidRatio) * 100)}%", color = SentinelBearRed, fontSize = 10.sp, fontWeight = FontWeight.Bold)
      }
      Spacer(modifier = Modifier.height(3.dp))
      LinearProgressIndicator(
        progress = { bidRatio },
        modifier = Modifier
          .fillMaxWidth()
          .height(4.dp),
        color = SentinelBullGreen,
        trackColor = SentinelBearRed
      )

      Spacer(modifier = Modifier.height(10.dp))

      // Columns header
      Row(modifier = Modifier.fillMaxWidth()) {
        Text(tr(lang, "Объём", "Size"), modifier = Modifier.weight(1f), color = SentinelTextMuted, fontSize = 10.sp)
        Text(tr(lang, "Цена Бид", "Bid Price"), modifier = Modifier.weight(1.2f), color = SentinelTextMuted, fontSize = 10.sp)
        Text(tr(lang, "Цена Аск", "Ask Price"), modifier = Modifier.weight(1.2f), color = SentinelTextMuted, fontSize = 10.sp)
        Text(tr(lang, "Объём", "Size"), modifier = Modifier.weight(1f), color = SentinelTextMuted, fontSize = 10.sp, textAlign = androidx.compose.ui.text.style.TextAlign.End)
      }

      Spacer(modifier = Modifier.height(6.dp))

      val rowsCount = kotlin.math.min(orderBook.bids.size, orderBook.asks.size).coerceAtMost(6)
      for (i in 0 until rowsCount) {
        val bid = orderBook.bids[i]
        val ask = orderBook.asks[i]
        val bidDepthFraction = (bid.total / maxTotal).toFloat().coerceIn(0.05f, 1f)
        val askDepthFraction = (ask.total / maxTotal).toFloat().coerceIn(0.05f, 1f)

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(20.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          // Bid side with depth bar
          Box(modifier = Modifier.weight(2.2f).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
            Box(
              modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(bidDepthFraction)
                .background(SentinelBullGreen.copy(alpha = 0.15f), RoundedCornerShape(2.dp))
            )
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp)) {
              Text(
                "%.3f".format(bid.size),
                color = SentinelTextSecondary,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.weight(1f)
              )
              Text(
                "%.2f".format(bid.price),
                color = SentinelBullGreen,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.weight(1.2f)
              )
            }
          }

          Spacer(modifier = Modifier.width(6.dp))

          // Ask side with depth bar
          Box(modifier = Modifier.weight(2.2f).fillMaxHeight(), contentAlignment = Alignment.CenterEnd) {
            Box(
              modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(askDepthFraction)
                .align(Alignment.CenterEnd)
                .background(SentinelBearRed.copy(alpha = 0.15f), RoundedCornerShape(2.dp))
            )
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp)) {
              Text(
                "%.2f".format(ask.price),
                color = SentinelBearRed,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.weight(1.2f)
              )
              Text(
                "%.3f".format(ask.size),
                color = SentinelTextSecondary,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.End
              )
            }
          }
        }
      }
    }
  }
}
