package com.harcama.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Bir hisse alış veya satış işlemi. Harcamalardan bağımsızdır. */
@Entity
@Table(name = "stock_trades", indexes = @Index(name = "idx_stock_trades_symbol", columnList = "symbol"))
public class StockTrade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String symbol;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TradeSide side;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal quantity;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal price;

    @Column(name = "trade_date", nullable = false)
    private LocalDate tradeDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "position_id")
    private StockPosition position;

    public StockTrade() {
    }

    public StockTrade(String symbol, TradeSide side, BigDecimal quantity, BigDecimal price, LocalDate tradeDate) {
        this.symbol = symbol;
        this.side = side;
        this.quantity = quantity;
        this.price = price;
        this.tradeDate = tradeDate;
    }

    public Long getId() { return id; }
    public String getSymbol() { return symbol; }
    public TradeSide getSide() { return side; }
    public BigDecimal getQuantity() { return quantity; }
    public BigDecimal getPrice() { return price; }
    public LocalDate getTradeDate() { return tradeDate; }

    public StockPosition getPosition() {
        return position;
    }

    public void setPosition(StockPosition position) {
        this.position = position;
    }
}
