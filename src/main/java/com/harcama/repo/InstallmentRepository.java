package com.harcama.repo;

import com.harcama.model.Installment;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InstallmentRepository extends JpaRepository<Installment, Long> {

    @Query("select e.paymentType, sum(i.amount) from Installment i join i.expense e "
            + "where i.dueMonth = :m group by e.paymentType")
    List<Object[]> sumByPaymentType(@Param("m") LocalDate month);

    @Query("select c.name, sum(i.amount) from Installment i join i.expense e join e.category c "
            + "where i.dueMonth = :m group by c.name order by sum(i.amount) desc")
    List<Object[]> sumByCategory(@Param("m") LocalDate month);

    @Query("select i.dueMonth, sum(i.amount) from Installment i "
            + "where i.dueMonth between :from and :to group by i.dueMonth order by i.dueMonth")
    List<Object[]> sumByMonth(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("select i from Installment i join fetch i.expense e join fetch e.category "
            + "where i.dueMonth = :m order by i.amount desc")
    List<Installment> findForMonth(@Param("m") LocalDate month);
}
