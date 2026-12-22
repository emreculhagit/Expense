package com.harcama.web;

import com.harcama.config.AppTime;
import com.harcama.model.PaymentType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

public class ExpenseForm {

    @NotBlank(message = "Harcama yerini yaz")
    @Size(max = 120, message = "En fazla 120 karakter")
    private String place;

    @NotNull(message = "Tutarı yaz")
    @DecimalMin(value = "0.01", message = "Tutar 0'dan büyük olmalı")
    private BigDecimal amount;

    @NotNull(message = "Ödeme tipini seç")
    private PaymentType paymentType;

    @NotNull(message = "Kategori seç")
    private Long categoryId;

    @NotNull(message = "Taksit sayısını yaz")
    @Min(value = 1, message = "En az 1")
    @Max(value = 36, message = "En fazla 36")
    private Integer installments = 1;

    @NotNull(message = "Tarihi seç")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate date = AppTime.today();

    public String getPlace() { return place; }
    public void setPlace(String place) { this.place = place; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public PaymentType getPaymentType() { return paymentType; }
    public void setPaymentType(PaymentType paymentType) { this.paymentType = paymentType; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public Integer getInstallments() { return installments; }
    public void setInstallments(Integer installments) { this.installments = installments; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
}
