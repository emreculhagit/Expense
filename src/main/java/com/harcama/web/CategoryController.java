package com.harcama.web;

import com.harcama.model.Category;
import com.harcama.repo.CategoryRepository;
import com.harcama.repo.ExpenseRepository;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class CategoryController {

    private final CategoryRepository categories;
    private final ExpenseRepository expenses;

    public CategoryController(CategoryRepository categories, ExpenseRepository expenses) {
        this.categories = categories;
        this.expenses = expenses;
    }

    @GetMapping("/categories")
    public String list(Model model) {
        List<Category> all = categories.findAllByOrderByNameAsc();
        Map<Long, Long> usage = new HashMap<>();
        for (Category c : all) {
            usage.put(c.getId(), expenses.countByCategoryId(c.getId()));
        }
        model.addAttribute("categories", all);
        model.addAttribute("usage", usage);
        return "categories";
    }

    @PostMapping("/categories")
    public String add(@RequestParam String name, RedirectAttributes ra) {
        String n = name.trim();
        if (n.isEmpty()) {
            ra.addFlashAttribute("err", "Kategori adını yaz");
        } else if (categories.existsByNameIgnoreCase(n)) {
            ra.addFlashAttribute("err", "\"" + n + "\" zaten var");
        } else {
            categories.save(new Category(n));
            ra.addFlashAttribute("ok", "Kategori eklendi");
        }
        return "redirect:/categories";
    }

    @PostMapping("/categories/{id}/rename")
    public String rename(@PathVariable Long id, @RequestParam String name, RedirectAttributes ra) {
        String n = name.trim();
        Category c = categories.findById(id).orElse(null);
        if (c == null) {
            ra.addFlashAttribute("err", "Kategori bulunamadı");
        } else if (n.isEmpty()) {
            ra.addFlashAttribute("err", "Kategori adı boş olamaz");
        } else if (!n.equalsIgnoreCase(c.getName()) && categories.existsByNameIgnoreCase(n)) {
            ra.addFlashAttribute("err", "\"" + n + "\" zaten var");
        } else {
            c.setName(n);
            categories.save(c);
            ra.addFlashAttribute("ok", "Kategori güncellendi");
        }
        return "redirect:/categories";
    }

    @PostMapping("/categories/{id}/toggle")
    public String toggle(@PathVariable Long id, RedirectAttributes ra) {
        categories.findById(id).ifPresent(c -> {
            c.setActive(!c.isActive());
            categories.save(c);
        });
        ra.addFlashAttribute("ok", "Kategori güncellendi");
        return "redirect:/categories";
    }

    @PostMapping("/categories/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        if (expenses.existsByCategoryId(id)) {
            ra.addFlashAttribute("err",
                    "Bu kategoride harcama var, silinemez. Formda görünmesin istiyorsan Gizle'yi kullan.");
        } else {
            categories.deleteById(id);
            ra.addFlashAttribute("ok", "Kategori silindi");
        }
        return "redirect:/categories";
    }
}
