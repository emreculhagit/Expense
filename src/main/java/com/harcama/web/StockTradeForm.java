package com.harcama.web;

import com.harcama.config.AppTime;
import com.harcama.model.TradeSide;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

public class StockTradeForm {

    @NotBlank(message = "Hisse kodunu yaz")
    @Pattern(regexp = "^\\s*[A-Za-z0-9.\\-]{1,20}\\s*$", message = "Sadece harf, rakam, nokta ve tire")
    private String symbol;

    @NotNull(message = "Alış mı satış mı seç")
    private TradeSide side = TradeSide.BUY;

    @NotNull(message = "Adedi yaz")
    @DecimalMin(value = "0.0001", message = "Adet 0'dan büyük olmalı")
    private BigDecimal quantity;

    @NotNull(message = "Fiyatı yaz")
    @DecimalMin(value = "0.0001", message = "Fiyat 0'dan büyük olmalı")
    private BigDecimal price;

    @NotNull(message = "Tarihi seç")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate date = AppTime.today();

    public String getSymbol() { return symbol; }
    public void setSymbol(String symbol) { this.symbol = symbol; }
    public TradeSide getSide() { return side; }
    public void setSide(TradeSide side) { this.side = side; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
}
