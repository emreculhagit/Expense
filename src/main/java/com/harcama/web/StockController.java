package com.harcama.web;

import com.harcama.model.TradeSide;
import com.harcama.service.PositionCalculator.Method;
import com.harcama.service.PortfolioService;
import com.harcama.service.StockService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class StockController {

    private final StockService service;
    private final PortfolioService portfolio;

    public StockController(StockService service, PortfolioService portfolio) {
        this.service = service;
        this.portfolio = portfolio;
    }

    @GetMapping("/stocks")
    public String portfolio(Model model) {

        model.addAttribute("pf", portfolio.build(Method.AVERAGE));
        model.addAttribute("trades", service.recent());

        return "stocks";
    }

    @GetMapping("/stocks/closed")
    public String closedPositions(Model model) {

        model.addAttribute("positions", service.closedPositions());

        return "stocks-closed";
    }

    @GetMapping("/stocks/new")
    public String newForm(Model model) {
        model.addAttribute("form", new StockTradeForm());
        model.addAttribute("sides", TradeSide.values());
        return "stock-form";
    }

    @PostMapping("/stocks")
    public String save(@Valid @ModelAttribute("form") StockTradeForm form, BindingResult result,
                       Model model, RedirectAttributes ra) {
        if (!result.hasErrors()) {
            try {
                service.add(form);
                ra.addFlashAttribute("ok", "İşlem kaydedildi");
                return "redirect:/stocks";
            } catch (IllegalStateException ex) {
                result.rejectValue("quantity", "oversell", ex.getMessage());
            }
        }
        model.addAttribute("sides", TradeSide.values());
        return "stock-form";
    }

    @PostMapping("/stocks/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        try {
            service.delete(id);
            ra.addFlashAttribute("ok", "İşlem silindi");
        } catch (IllegalStateException ex) {
            ra.addFlashAttribute("err", "Silinemedi: sonraki satışlar bu alışa dayanıyor. " + ex.getMessage());
        }
        return "redirect:/stocks";
    }
}
