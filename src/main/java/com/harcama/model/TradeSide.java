package com.harcama.model;

public enum TradeSide {
    BUY("Alış"),
    SELL("Satış");

    private final String label;

    TradeSide(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
