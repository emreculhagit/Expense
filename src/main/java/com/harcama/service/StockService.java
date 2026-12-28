
package com.harcama.service;

import com.harcama.model.StockPosition;
import com.harcama.model.StockTrade;
import com.harcama.model.TradeSide;
import com.harcama.repo.StockPositionRepository;
import com.harcama.repo.StockTradeRepository;
import com.harcama.service.PositionCalculator.Method;
import com.harcama.service.PositionCalculator.Position;
import com.harcama.web.StockTradeForm;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StockService {

    private final StockTradeRepository repo;
    private final StockPositionRepository positionRepo;

    public StockService(
            StockTradeRepository repo,
            StockPositionRepository positionRepo) {
        this.repo = repo;
        this.positionRepo = positionRepo;
    }

    // Kapanmış pozisyon ekranında kullanılacak veriler
    public record ClosedPositionView(
            String symbol,
            LocalDate openedAt,
            LocalDate closedAt,
            BigDecimal buyCost,
            BigDecimal sellAmount,
            BigDecimal realizedPnl
    ) {}

    /**
     * İşlemi kaydeder.
     * Satış eldeki adedi aşıyorsa IllegalStateException fırlatır.
     */
    @Transactional
    public void add(StockTradeForm f) {

        String symbol = f.getSymbol().trim().toUpperCase(Locale.ROOT);

        BigDecimal quantity = f.getQuantity().setScale(4, RoundingMode.HALF_UP);
        BigDecimal price = f.getPrice().setScale(4, RoundingMode.HALF_UP);

        StockPosition position = positionRepo
                .findBySymbolAndClosedAtIsNull(symbol)
                .orElse(null);

        // Alış işleminde açık pozisyon yoksa yeni pozisyon oluştur.
        if (f.getSide() == TradeSide.BUY && position == null) {
            position = positionRepo.save(
                    new StockPosition(symbol, f.getDate())
            );
        }

        // Satış işleminde açık pozisyon bulunması zorunlu.
        if (f.getSide() == TradeSide.SELL && position == null) {
            throw new IllegalStateException(
                    symbol + " için açık pozisyon bulunamadı."
            );
        }

        StockTrade trade = new StockTrade(
                symbol,
                f.getSide(),
                quantity,
                price,
                f.getDate()
        );

        trade.setPosition(position);

        // Yalnızca bu pozisyonun işlemlerini hesapla.
        List<StockTrade> positionTrades = new ArrayList<>(
                repo.findByPositionIdOrderByTradeDateAscIdAsc(position.getId())
        );

        positionTrades.add(trade);

        List<Position> calculated =
                PositionCalculator.calculate(positionTrades, Method.AVERAGE);

        Position result = calculated.get(0);

        // Hisse adedi sıfırlandıysa pozisyonu kapat.
        if (result.quantity().compareTo(BigDecimal.ZERO) == 0) {
            position.setClosedAt(f.getDate());
        }

        repo.save(trade);
        positionRepo.save(position);
    }

    /**
     * Silme, sonraki satışları geçersiz kılacaksa IllegalStateException fırlatır.
     */
    @Transactional
    public void delete(Long id) {

        StockTrade trade = repo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("İşlem bulunamadı."));

        StockPosition position = trade.getPosition();

        // Eski, henüz pozisyona bağlanmamış kayıtlar için
        if (position == null) {
            repo.delete(trade);
            return;
        }

        // Silinecek işlem dışındaki pozisyon işlemleri
        List<StockTrade> remaining = new ArrayList<>(
                repo.findByPositionIdOrderByTradeDateAscIdAsc(position.getId())
        );

        remaining.removeIf(t -> t.getId().equals(id));

        // Hiç işlem kalmadıysa pozisyonu da sil.
        if (remaining.isEmpty()) {
            repo.delete(trade);
            positionRepo.delete(position);
            return;
        }

        // Kalan işlemlerin geçerliliğini kontrol et.
        Position result = PositionCalculator
                .calculate(remaining, Method.AVERAGE)
                .get(0);

        // İşlem geçerliyse sil.
        repo.delete(trade);

        // Pozisyonun açık/kapalı durumunu güncelle.
        if (result.quantity().compareTo(BigDecimal.ZERO) == 0) {
            LocalDate lastTradeDate = remaining.stream()
                    .map(StockTrade::getTradeDate)
                    .max(LocalDate::compareTo)
                    .orElse(position.getOpenedAt());

            position.setClosedAt(lastTradeDate);
        } else {
            position.setClosedAt(null);
        }

        positionRepo.save(position);
    }

    @Transactional(readOnly = true)
    public List<Position> positions(Method method) {
        return PositionCalculator.calculate(repo.findAll(), method);
    }

    @Transactional(readOnly = true)
    public List<StockTrade> recent() {
        return repo.findRecentOpenPositionTrades(PageRequest.of(0, 100));
    }

    public static BigDecimal sumCost(List<Position> positions) {
        return positions.stream()
                .map(Position::totalCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public static BigDecimal sumRealized(List<Position> positions) {
        return positions.stream()
                .map(Position::realizedPnl)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Eski işlemleri pozisyon kayıtlarına bağlar.
     */
    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void migrateOldTrades() {

        List<StockTrade> oldTrades =
                repo.findByPositionIsNullOrderByTradeDateAscIdAsc();

        Map<String, StockPosition> activePositions = new HashMap<>();
        Map<String, BigDecimal> quantities = new HashMap<>();

        for (StockTrade trade : oldTrades) {

            String symbol = trade.getSymbol();
            BigDecimal quantity = quantities.getOrDefault(symbol, BigDecimal.ZERO);

            if (trade.getSide() == TradeSide.BUY) {

                StockPosition position = activePositions.get(symbol);

                if (position == null) {
                    position = positionRepo.save(
                            new StockPosition(symbol, trade.getTradeDate())
                    );
                    activePositions.put(symbol, position);
                }

                trade.setPosition(position);
                quantity = quantity.add(trade.getQuantity());

            } else {

                StockPosition position = activePositions.get(symbol);

                if (position == null || quantity.compareTo(trade.getQuantity()) < 0) {
                    throw new IllegalStateException(
                            "Eski işlemlerde geçersiz satış bulundu: " + symbol
                    );
                }

                trade.setPosition(position);
                quantity = quantity.subtract(trade.getQuantity());

                if (quantity.compareTo(BigDecimal.ZERO) == 0) {
                    position.setClosedAt(trade.getTradeDate());
                    activePositions.remove(symbol);
                }
            }

            quantities.put(symbol, quantity);
        }

        repo.saveAll(oldTrades);
        positionRepo.saveAll(activePositions.values());
    }

    @Transactional(readOnly = true)
    public List<Position> openPositions() {

        return positionRepo.findByClosedAtIsNull().stream()
                .map(position -> PositionCalculator.calculate(
                        repo.findByPositionIdOrderByTradeDateAscIdAsc(position.getId()),
                        Method.AVERAGE
                ).get(0))
                .toList();
    }

    /**
     * Kapanmış pozisyonları alış maliyeti, satış tutarı
     * ve gerçekleşen kâr/zarar bilgileriyle getirir.
     */
    @Transactional(readOnly = true)
    public List<ClosedPositionView> closedPositions() {

        return positionRepo.findByClosedAtIsNotNullOrderByClosedAtDesc()
                .stream()
                .map(position -> {

                    List<StockTrade> trades =
                            repo.findByPositionIdOrderByTradeDateAscIdAsc(position.getId());

                    BigDecimal buyCost = trades.stream()
                            .filter(t -> t.getSide() == TradeSide.BUY)
                            .map(t -> t.getQuantity().multiply(t.getPrice()))
                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                    BigDecimal sellAmount = trades.stream()
                            .filter(t -> t.getSide() == TradeSide.SELL)
                            .map(t -> t.getQuantity().multiply(t.getPrice()))
                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                    Position calculated =
                            PositionCalculator.calculate(trades, Method.AVERAGE).get(0);

                    return new ClosedPositionView(
                            position.getSymbol(),
                            position.getOpenedAt(),
                            position.getClosedAt(),
                            buyCost,
                            sellAmount,
                            calculated.realizedPnl()
                    );
                })
                .toList();
    }
}
