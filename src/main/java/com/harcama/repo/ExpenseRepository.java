package com.harcama.repo;

import com.harcama.model.Expense;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    @Query("select e from Expense e join fetch e.category order by e.expenseDate desc, e.id desc")
    List<Expense> findRecent(Pageable pageable);

    boolean existsByCategoryId(Long categoryId);

    long countByCategoryId(Long categoryId);
}
