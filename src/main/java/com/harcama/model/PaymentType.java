package com.harcama.model;

public enum PaymentType {
    MAXIMUM("Maximum"),
    QNB("QNB"),
    NAKIT("Nakit");

    private final String label;

    PaymentType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
