package com.harcama.repo;

import com.harcama.model.StockPosition;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StockPositionRepository extends JpaRepository<StockPosition, Long> {

    Optional<StockPosition> findBySymbolAndClosedAtIsNull(String symbol);

    List<StockPosition> findByClosedAtIsNull();

    List<StockPosition> findByClosedAtIsNotNullOrderByClosedAtDesc();

    long countByClosedAtIsNotNull();
}