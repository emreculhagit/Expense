package com.harcama.config;

import com.harcama.model.Category;
import com.harcama.repo.CategoryRepository;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedCategories(CategoryRepository repo) {
        return args -> {
            if (repo.count() == 0) {
                List.of("Market", "Fatura", "Akaryakıt", "Giyim", "Eğlence", "Seyahat", "Tatil")
                        .forEach(n -> repo.save(new Category(n)));
            }
        };
    }
}
