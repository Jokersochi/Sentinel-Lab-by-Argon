package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.Language
import androidx.compose.runtime.CompositionLocalProvider
import com.example.sentinel.ui.AppLanguage
import com.example.sentinel.ui.LocalAppLanguage
import com.example.sentinel.ui.SentinelStrings.tr
import com.example.sentinel.ui.SentinelViewModel
import com.example.sentinel.ui.screens.MarketWatchScreen
import com.example.sentinel.ui.screens.PortfolioScreen
import com.example.sentinel.ui.screens.QuantLabScreen
import com.example.sentinel.ui.screens.StrategiesScreen
import com.example.sentinel.ui.screens.TradingScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.SentinelBackground
import com.example.ui.theme.SentinelBullGreen
import com.example.ui.theme.SentinelCyan
import com.example.ui.theme.SentinelGold
import com.example.ui.theme.SentinelSurface
import com.example.ui.theme.SentinelSurfaceCard
import com.example.ui.theme.SentinelTextMuted
import com.example.ui.theme.SentinelTextPrimary

class MainActivity : ComponentActivity() {
  private val viewModel: SentinelViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        SentinelApp(viewModel = viewModel)
      }
    }
  }
}

@Composable
fun SentinelApp(viewModel: SentinelViewModel) {
  val selectedTab by viewModel.selectedTab.collectAsState()
  val portfolio by viewModel.portfolio.collectAsState()
  val apiStatus by viewModel.apiStatus.collectAsState()
  val feedbackMsg by viewModel.userFeedback.collectAsState()
  val lang by viewModel.language.collectAsState()
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(feedbackMsg) {
    feedbackMsg?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      viewModel.clearFeedback()
    }
  }

  CompositionLocalProvider(LocalAppLanguage provides lang) {
    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = SentinelBackground,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      topBar = {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          color = SentinelSurface,
          tonalElevation = 4.dp
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .statusBarsPadding()
              .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            // Logo & Name
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .size(32.dp)
                  .background(SentinelCyan.copy(alpha = 0.2f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
              ) {
                Icon(Icons.Default.Shield, contentDescription = null, tint = SentinelCyan, modifier = Modifier.size(18.dp))
              }
              Spacer(modifier = Modifier.width(8.dp))
              Column {
                Text(
                  "SENTINEL LAB",
                  color = SentinelTextPrimary,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Black,
                  letterSpacing = 1.sp
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Box(
                    modifier = Modifier
                      .size(6.dp)
                      .background(if (apiStatus.isOnline) SentinelBullGreen else SentinelGold, CircleShape)
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  val feedLabel = if (apiStatus.mode == com.example.sentinel.domain.model.DataSourceMode.LIVE_API) {
                    "BINANCE API ${if (apiStatus.latencyMs > 0) "(${apiStatus.latencyMs}${tr(lang, "мс", "ms")})" else ""}"
                  } else tr(lang, "СИМУЛЯЦИЯ", "SIMULATION")
                  Text(
                    feedLabel,
                    color = if (apiStatus.isOnline) SentinelBullGreen else SentinelGold,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                  )
                }
              }
            }

            // Right Controls: Language Switcher & Quick Equity Badge
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = SentinelCyan.copy(alpha = 0.16f),
                modifier = Modifier
                  .clickable { viewModel.toggleLanguage() }
                  .testTag("language_toggle_button")
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Icon(
                    Icons.Default.Language,
                    contentDescription = tr(lang, "Сменить язык", "Switch language"),
                    tint = SentinelCyan,
                    modifier = Modifier.size(13.dp)
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    lang.displayLabel,
                    color = SentinelCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                  )
                }
              }

              Surface(
                shape = RoundedCornerShape(8.dp),
                color = SentinelSurfaceCard
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(tr(lang, "КАП: ", "EQ: "), color = SentinelTextMuted, fontSize = 11.sp)
                  Text(
                    "$${"%,.0f".format(portfolio.totalEquity)}",
                    color = SentinelCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                  )
                }
              }
            }
          }
        }
      },
      bottomBar = {
        NavigationBar(
          modifier = Modifier.navigationBarsPadding(),
          containerColor = SentinelSurface,
          tonalElevation = 8.dp
        ) {
          val navItems = listOf(
            Triple(tr(lang, "Рынки", "Markets"), Icons.Default.CandlestickChart, 0),
            Triple(tr(lang, "Стратегии", "Strategies"), Icons.Default.AutoGraph, 1),
            Triple(tr(lang, "Торговля", "Trade"), Icons.Default.CurrencyExchange, 2),
            Triple(tr(lang, "Портфель", "Portfolio"), Icons.Default.AccountBalanceWallet, 3),
            Triple(tr(lang, "Лаборатория", "Quant Lab"), Icons.Default.Science, 4)
          )

          navItems.forEach { (label, icon, index) ->
            NavigationBarItem(
              selected = selectedTab == index,
              onClick = { viewModel.setTab(index) },
              icon = { Icon(icon, contentDescription = label) },
              label = { Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) },
              modifier = Modifier.testTag("nav_tab_$index"),
              colors = NavigationBarItemDefaults.colors(
                selectedIconColor = SentinelCyan,
                selectedTextColor = SentinelCyan,
                indicatorColor = SentinelCyan.copy(alpha = 0.2f),
                unselectedIconColor = SentinelTextMuted,
                unselectedTextColor = SentinelTextMuted
              )
            )
          }
        }
      }
    ) { innerPadding ->
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
      ) {
        AnimatedContent(
          targetState = selectedTab,
          transitionSpec = { fadeIn() togetherWith fadeOut() },
          label = "TabContent"
        ) { tab ->
          when (tab) {
            0 -> MarketWatchScreen(viewModel = viewModel, onNavigateToTrade = { viewModel.setTab(2) })
            1 -> StrategiesScreen(viewModel = viewModel)
            2 -> TradingScreen(viewModel = viewModel)
            3 -> PortfolioScreen(viewModel = viewModel)
            4 -> QuantLabScreen(viewModel = viewModel)
          }
        }
      }
    }
  }
}
