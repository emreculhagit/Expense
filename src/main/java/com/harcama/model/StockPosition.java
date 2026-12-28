package com.harcama.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "stock_positions")
public class StockPosition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String symbol;

    @Column(nullable = false)
    private LocalDate openedAt;

    private LocalDate closedAt;

    public StockPosition() {
    }

    public StockPosition(String symbol, LocalDate openedAt) {
        this.symbol = symbol;
        this.openedAt = openedAt;
    }

    public Long getId() {
        return id;
    }

    public String getSymbol() {
        return symbol;
    }

    public LocalDate getOpenedAt() {
        return openedAt;
    }

    public LocalDate getClosedAt() {
        return closedAt;
    }

    public void setClosedAt(LocalDate closedAt) {
        this.closedAt = closedAt;
    }
}