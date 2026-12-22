package com.harcama.web;

import com.harcama.config.AppTime;
import com.harcama.model.PaymentType;
import com.harcama.service.ReportService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class DashboardController {

    private static final Locale TR = Locale.forLanguageTag("tr-TR");
    private static final DateTimeFormatter LONG = DateTimeFormatter.ofPattern("MMMM yyyy", TR);
    private static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("MMM yy", TR);

    private final ReportService reports;

    public DashboardController(ReportService reports) {
        this.reports = reports;
    }

    @GetMapping("/dashboard")
    public String dashboard(@RequestParam(name = "ay", required = false)
                            @DateTimeFormat(pattern = "yyyy-MM") YearMonth ay,
                            Model model) {
        YearMonth month = ay != null ? ay : AppTime.thisMonth();

        Map<PaymentType, BigDecimal> byType = reports.totalsByType(month);
        Map<String, BigDecimal> byCategory = reports.totalsByCategory(month);
        BigDecimal total = byType.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal prevTotal = reports.totalsByType(month.minusMonths(1)).values().stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Gecen aya gore degisim metni
        String diffText = null;
        if (prevTotal.signum() > 0) {
            BigDecimal pct = total.subtract(prevTotal).multiply(BigDecimal.valueOf(100))
                    .divide(prevTotal, 1, RoundingMode.HALF_UP);
            String sign = pct.signum() > 0 ? "+" : "";
            diffText = "Geçen aya göre " + sign + pct.toPlainString().replace('.', ',') + "%";
        }

        // 12 aylik gorunum: 5 ay geri, 6 ay ileri (ileri aylar taksit yukunu gosterir)
        YearMonth from = month.minusMonths(5);
        YearMonth to = month.plusMonths(6);
        Map<YearMonth, BigDecimal> trend = reports.trend(from, to);
        List<String> trendLabels = new ArrayList<>();
        int selectedIndex = 0;
        int idx = 0;
        for (YearMonth m : trend.keySet()) {
            trendLabels.add(m.format(SHORT));
            if (m.equals(month)) {
                selectedIndex = idx;
            }
            idx++;
        }

        model.addAttribute("monthLabel", month.format(LONG));
        model.addAttribute("ayValue", month.toString());
        model.addAttribute("prevMonth", month.minusMonths(1).toString());
        model.addAttribute("nextMonth", month.plusMonths(1).toString());
        model.addAttribute("total", total);
        model.addAttribute("diffText", diffText);
        model.addAttribute("typeTotals", byType);
        model.addAttribute("categoryTotals", byCategory);
        model.addAttribute("typeLabels", byType.keySet().stream().map(PaymentType::getLabel).toList());
        model.addAttribute("typeValues", new ArrayList<>(byType.values()));
        model.addAttribute("categoryLabels", new ArrayList<>(byCategory.keySet()));
        model.addAttribute("categoryValues", new ArrayList<>(byCategory.values()));
        model.addAttribute("trendLabels", trendLabels);
        model.addAttribute("trendValues", new ArrayList<>(trend.values()));
        model.addAttribute("trendSelected", selectedIndex);
        model.addAttribute("rows", reports.rowsForMonth(month));
        return "dashboard";
    }
}
