package com.harcama.web;

import com.harcama.model.PaymentType;
import com.harcama.repo.CategoryRepository;
import com.harcama.repo.ExpenseRepository;
import com.harcama.service.ExpenseService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ExpenseController {

    private final ExpenseService service;
    private final ExpenseRepository expenses;
    private final CategoryRepository categories;

    public ExpenseController(ExpenseService service, ExpenseRepository expenses, CategoryRepository categories) {
        this.service = service;
        this.expenses = expenses;
        this.categories = categories;
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/dashboard";
    }

    @GetMapping("/expenses/new")
    public String newForm(Model model) {
        model.addAttribute("form", new ExpenseForm());
        fillFormModel(model);
        return "expense-form";
    }

    @PostMapping("/expenses")
    public String save(@Valid @ModelAttribute("form") ExpenseForm form, BindingResult result,
                       Model model, RedirectAttributes ra) {
        if (!result.hasErrors()) {
            try {
                service.create(form);
                ra.addFlashAttribute("ok", "Harcama kaydedildi");
                return "redirect:/expenses/new";
            } catch (IllegalArgumentException ex) {
                result.rejectValue("categoryId", "invalid", ex.getMessage());
            }
        }
        fillFormModel(model);
        return "expense-form";
    }

    @GetMapping("/expenses")
    public String list(Model model) {
        model.addAttribute("expenses", expenses.findRecent(PageRequest.of(0, 100)));
        return "expenses";
    }

    @PostMapping("/expenses/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        service.delete(id);
        ra.addFlashAttribute("ok", "Harcama silindi");
        return "redirect:/expenses";
    }

    private void fillFormModel(Model model) {
        model.addAttribute("categories", categories.findByActiveTrueOrderByNameAsc());
        model.addAttribute("paymentTypes", PaymentType.values());
    }
}
