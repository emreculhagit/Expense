package com.harcama.service;

import com.harcama.model.Installment;
import com.harcama.model.PaymentType;
import com.harcama.repo.InstallmentRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReportService {

    private final InstallmentRepository repo;

    public ReportService(InstallmentRepository repo) {
        this.repo = repo;
    }

    /** Ay icin her odeme tipinin toplami (harcama olmasa da 0 ile listelenir). */
    public Map<PaymentType, BigDecimal> totalsByType(YearMonth ym) {
        Map<PaymentType, BigDecimal> map = new EnumMap<>(PaymentType.class);
        for (PaymentType t : PaymentType.values()) {
            map.put(t, BigDecimal.ZERO);
        }
        for (Object[] r : repo.sumByPaymentType(ym.atDay(1))) {
            map.put((PaymentType) r[0], (BigDecimal) r[1]);
        }
        return map;
    }

    /** Ay icin kategori toplamlari, buyukten kucuge. */
    public Map<String, BigDecimal> totalsByCategory(YearMonth ym) {
        Map<String, BigDecimal> map = new LinkedHashMap<>();
        for (Object[] r : repo.sumByCategory(ym.atDay(1))) {
            map.put((String) r[0], (BigDecimal) r[1]);
        }
        return map;
    }

    /** [from, to] araligindaki her ayin toplami; bos aylar 0 olarak gelir. */
    public Map<YearMonth, BigDecimal> trend(YearMonth from, YearMonth to) {
        Map<YearMonth, BigDecimal> map = new LinkedHashMap<>();
        for (YearMonth m = from; !m.isAfter(to); m = m.plusMonths(1)) {
            map.put(m, BigDecimal.ZERO);
        }
        for (Object[] r : repo.sumByMonth(from.atDay(1), to.atDay(1))) {
            map.put(YearMonth.from((LocalDate) r[0]), (BigDecimal) r[1]);
        }
        return map;
    }

    public List<Installment> rowsForMonth(YearMonth ym) {
        return repo.findForMonth(ym.atDay(1));
    }
}
