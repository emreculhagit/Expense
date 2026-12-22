package com.harcama.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Bir harcamanin belirli bir aya dusen payi. Tek cekim de 1 taksit sayilir. */
@Entity
@Table(name = "installments", indexes = @Index(name = "idx_installments_month", columnList = "due_month"))
public class Installment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "expense_id")
    private Expense expense;

    @Column(name = "installment_no", nullable = false)
    private int installmentNo;

    /** Ayin ilk gunu olarak saklanir (orn. 2027-01-01). */
    @Column(name = "due_month", nullable = false)
    private LocalDate dueMonth;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    public Installment() {
    }

    public Installment(int installmentNo, LocalDate dueMonth, BigDecimal amount) {
        this.installmentNo = installmentNo;
        this.dueMonth = dueMonth;
        this.amount = amount;
    }

    public Long getId() { return id; }
    public Expense getExpense() { return expense; }
    public void setExpense(Expense expense) { this.expense = expense; }
    public int getInstallmentNo() { return installmentNo; }
    public LocalDate getDueMonth() { return dueMonth; }
    public BigDecimal getAmount() { return amount; }
}
