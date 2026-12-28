package com.harcama.repo;

import com.harcama.model.StockTrade;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface StockTradeRepository extends JpaRepository<StockTrade, Long> {

    @Query("select t from StockTrade t order by t.tradeDate desc, t.id desc")
    List<StockTrade> findRecent(Pageable pageable);

    List<StockTrade> findByPositionId(Long positionId);

    List<StockTrade> findByPositionIsNullOrderByTradeDateAscIdAsc();

    List<StockTrade> findByPositionIdOrderByTradeDateAscIdAsc(Long positionId);

    @Query("""
    SELECT t FROM StockTrade t
    WHERE t.position.closedAt IS NULL
    ORDER BY t.tradeDate DESC, t.id DESC
""")
    List<StockTrade> findRecentOpenPositionTrades(Pageable pageable);
}
