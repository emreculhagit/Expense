package com.harcama.service;

import com.harcama.model.Category;
import com.harcama.model.Expense;
import com.harcama.model.Installment;
import com.harcama.model.PaymentType;
import com.harcama.repo.CategoryRepository;
import com.harcama.repo.ExpenseRepository;
import com.harcama.web.ExpenseForm;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExpenseService {

    private final ExpenseRepository expenses;
    private final CategoryRepository categories;

    public ExpenseService(ExpenseRepository expenses, CategoryRepository categories) {
        this.expenses = expenses;
        this.categories = categories;
    }

    /**
     * Harcamayi kaydeder ve taksitleri aylara dagitir.
     * Ilk taksit harcama tarihinin ayina yazilir, sonrakiler birer ay ileri.
     * Nakit odemeler her zaman tek parcadir.
     */
    @Transactional
    public Expense create(ExpenseForm form) {
        Category category = categories.findById(form.getCategoryId())
                .orElseThrow(() -> new IllegalArgumentException("Kategori bulunamadı"));
        if (!category.isActive()) {
            throw new IllegalArgumentException("Bu kategori pasif, başka bir kategori seç");
        }

        BigDecimal total = form.getAmount().setScale(2, RoundingMode.HALF_UP);
        int count = form.getPaymentType() == PaymentType.NAKIT ? 1 : form.getInstallments();

        Expense e = new Expense();
        e.setPlace(form.getPlace().trim());
        e.setTotalAmount(total);
        e.setPaymentType(form.getPaymentType());
        e.setCategory(category);
        e.setInstallmentCount(count);
        e.setExpenseDate(form.getDate());

        List<BigDecimal> parts = InstallmentCalculator.split(total, count);
        LocalDate firstMonth = form.getDate().withDayOfMonth(1);
        for (int i = 0; i < count; i++) {
            e.addInstallment(new Installment(i + 1, firstMonth.plusMonths(i), parts.get(i)));
        }
        return expenses.save(e);
    }

    @Transactional
    public void delete(Long id) {
        expenses.deleteById(id);
    }
}
