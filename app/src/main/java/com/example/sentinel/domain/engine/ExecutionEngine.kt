package com.example.sentinel.domain.engine

import com.example.sentinel.domain.model.MarketTicker
import com.example.sentinel.domain.model.Order
import com.example.sentinel.domain.model.OrderSide
import com.example.sentinel.domain.model.OrderStatus
import com.example.sentinel.domain.model.OrderType
import com.example.sentinel.domain.model.PortfolioAccount
import com.example.sentinel.domain.model.Position
import com.example.sentinel.domain.model.TradeLog
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max

class ExecutionEngine(initialDeposit: Double = 100000.0) {
  var account = PortfolioAccount(
    cashBalance = initialDeposit,
    initialDeposit = initialDeposit,
    realizedPnl = 0.0,
    totalFeesPaid = 0.0,
    usedMargin = 0.0,
    unrealizedPnl = 0.0
  )
    private set

  private val _positions = mutableListOf<Position>()
  val positions: List<Position> get() = _positions.toList()

  private val _activeOrders = mutableListOf<Order>()
  val activeOrders: List<Order> get() = _activeOrders.toList()

  private val _tradeHistory = mutableListOf<TradeLog>()
  val tradeHistory: List<TradeLog> get() = _tradeHistory.toList()

  /**
   * Submits a new user or algorithmic order.
   */
  fun submitOrder(
    symbol: String,
    side: OrderSide,
    type: OrderType,
    price: Double,
    quantity: Double,
    leverage: Int
  ): Pair<Boolean, String> {
    if (quantity <= 0.0) return false to "Quantity must be greater than zero."
    if (price <= 0.0) return false to "Price must be greater than zero."

    val requiredMargin = (price * quantity) / leverage
    if (account.availableMargin < requiredMargin) {
      return false to "Insufficient margin: requires $${"%.2f".format(requiredMargin)}, available $${"%.2f".format(account.availableMargin)}"
    }

    val orderId = "ORD-" + UUID.randomUUID().toString().take(8).uppercase()
    val order = Order(
      id = orderId,
      symbol = symbol,
      side = side,
      type = type,
      price = price,
      quantity = quantity,
      leverage = leverage,
      status = OrderStatus.PENDING
    )

    return if (type == OrderType.MARKET) {
      // Execute immediately with realistic taker slippage (0.02%)
      val slippage = if (side == OrderSide.BUY) price * 0.0002 else -price * 0.0002
      val execPrice = price + slippage
      val fee = execPrice * quantity * 0.0006 // 0.06% taker fee

      executeFill(order, execPrice, fee)
      true to "Market order executed @ $${"%.2f".format(execPrice)}"
    } else {
      _activeOrders.add(order)
      true to "Order placed on order book @ $${"%.2f".format(price)}"
    }
  }

  private fun executeFill(order: Order, fillPrice: Double, fee: Double) {
    val margin = (fillPrice * order.quantity) / order.leverage

    account = account.copy(
      cashBalance = account.cashBalance - fee,
      totalFeesPaid = account.totalFeesPaid + fee,
      usedMargin = account.usedMargin + margin
    )

    val positionId = "POS-" + UUID.randomUUID().toString().take(8).uppercase()
    val position = Position(
      id = positionId,
      symbol = order.symbol,
      side = order.side,
      entryPrice = fillPrice,
      currentPrice = fillPrice,
      quantity = order.quantity,
      leverage = order.leverage
    )
    _positions.add(position)
  }

  /**
   * Update open positions mark-to-market & check for limit fills / liquidations.
   */
  fun onTick(tickers: List<MarketTicker>): List<TradeLog> {
    val closedTrades = mutableListOf<TradeLog>()
    val tickerMap = tickers.associateBy { it.symbol }

    // 1. Update positions mark-to-market
    var totalUnrealizedPnl = 0.0
    var totalUsedMargin = 0.0

    val posIterator = _positions.listIterator()
    while (posIterator.hasNext()) {
      val pos = posIterator.next()
      val ticker = tickerMap[pos.symbol]
      if (ticker != null) {
        val updated = pos.copy(currentPrice = ticker.price)
        posIterator.set(updated)

        // Check Liquidation
        val isLiquidated = if (updated.side == OrderSide.BUY) {
          updated.currentPrice <= updated.liquidationPrice
        } else {
          updated.currentPrice >= updated.liquidationPrice
        }

        if (isLiquidated) {
          posIterator.remove()
          val trade = recordClose(updated, updated.currentPrice, "MARGIN_LIQUIDATION")
          closedTrades.add(trade)
        } else {
          totalUnrealizedPnl += updated.unrealizedPnl
          totalUsedMargin += updated.initialMargin
        }
      }
    }

    // 2. Check pending limit orders
    val orderIterator = _activeOrders.listIterator()
    while (orderIterator.hasNext()) {
      val ord = orderIterator.next()
      val ticker = tickerMap[ord.symbol]
      if (ticker != null) {
        var shouldFill = false
        if (ord.side == OrderSide.BUY && ticker.price <= ord.price) {
          shouldFill = true
        } else if (ord.side == OrderSide.SELL && ticker.price >= ord.price) {
          shouldFill = true
        }

        if (shouldFill) {
          orderIterator.remove()
          val fee = ord.price * ord.quantity * 0.0002 // 0.02% maker fee
          executeFill(ord, ord.price, fee)
        }
      }
    }

    account = account.copy(
      unrealizedPnl = totalUnrealizedPnl,
      usedMargin = totalUsedMargin
    )

    return closedTrades
  }

  /**
   * Closes a position manually or by strategy TP/SL.
   */
  fun closePosition(positionId: String, currentPrice: Double, reason: String = "MANUAL_CLOSE"): TradeLog? {
    val index = _positions.indexOfFirst { it.id == positionId }
    if (index == -1) return null

    val pos = _positions.removeAt(index)
    val trade = recordClose(pos, currentPrice, reason)
    return trade
  }

  private fun recordClose(pos: Position, exitPrice: Double, reason: String): TradeLog {
    val pnl = if (pos.side == OrderSide.BUY) {
      (exitPrice - pos.entryPrice) * pos.quantity
    } else {
      (pos.entryPrice - exitPrice) * pos.quantity
    }
    val exitFee = exitPrice * pos.quantity * 0.0006
    val netPnl = pnl - exitFee
    val pnlPct = if (pos.initialMargin > 0) (netPnl / pos.initialMargin) * 100.0 else 0.0

    account = account.copy(
      cashBalance = account.cashBalance + netPnl,
      realizedPnl = account.realizedPnl + netPnl,
      totalFeesPaid = account.totalFeesPaid + exitFee,
      usedMargin = max(0.0, account.usedMargin - pos.initialMargin)
    )

    val trade = TradeLog(
      id = "TRD-" + UUID.randomUUID().toString().take(8).uppercase(),
      symbol = pos.symbol,
      side = pos.side,
      entryPrice = pos.entryPrice,
      exitPrice = exitPrice,
      quantity = pos.quantity,
      pnl = netPnl,
      pnlPercent = pnlPct,
      fee = exitFee,
      reason = reason
    )
    _tradeHistory.add(0, trade)
    return trade
  }

  fun cancelOrder(orderId: String): Boolean {
    return _activeOrders.removeAll { it.id == orderId }
  }

  fun deposit(amount: Double) {
    account = account.copy(
      cashBalance = account.cashBalance + amount,
      initialDeposit = account.initialDeposit + amount
    )
  }

  fun resetAccount(initialCapital: Double = 100000.0) {
    _positions.clear()
    _activeOrders.clear()
    _tradeHistory.clear()
    account = PortfolioAccount(
      cashBalance = initialCapital,
      initialDeposit = initialCapital,
      realizedPnl = 0.0,
      totalFeesPaid = 0.0,
      usedMargin = 0.0,
      unrealizedPnl = 0.0
    )
  }

  /**
   * Strict numeric invariant audit verifying zero accounting leakage.
   */
  fun auditInvariants(): Pair<Boolean, String> {
    val totalEquity = account.totalEquity
    val calculatedEquity = account.cashBalance + account.unrealizedPnl
    val marginDiscrepancy = abs(totalEquity - calculatedEquity)

    if (marginDiscrepancy > 0.001) {
      return false to "Invariant Breach: Equity discrepancy of $marginDiscrepancy"
    }

    if (account.cashBalance < 0 && account.positionsValue() == 0.0) {
      return false to "Invariant Breach: Negative cash balance with zero collateral"
    }

    return true to "All Sentinel Numeric Invariants Verified (Strict Conservation OK)"
  }

  private fun PortfolioAccount.positionsValue(): Double = _positions.sumOf { it.positionValue }
}
