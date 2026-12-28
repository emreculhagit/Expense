package com.harcama.service;

import com.harcama.model.StockTrade;
import com.harcama.model.TradeSide;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Hisse işlemlerinden her sembol için eldeki adet, ortalama maliyet ve gerçekleşen kâr/zararı hesaplar.
 *
 * FIFO: Satışlar en eski alımlardan düşer, ortalama kalan alımların ortalamasıdır.
 * AVERAGE: Ağırlıklı ortalama maliyet; satış ortalama maliyeti değiştirmez.
 */
public final class PositionCalculator {

    public enum Method { FIFO, AVERAGE }

    public record Lot(BigDecimal quantity, BigDecimal price) {
    }

    public record Position(String symbol, BigDecimal quantity, BigDecimal avgCost,
                           BigDecimal totalCost, BigDecimal realizedPnl, List<Lot> lots) {
    }

    // Aynı gün içinde önce alışlar işlenir, sonra satışlar, sonra giriş sırası.
    private static final Comparator<StockTrade> ORDER = Comparator
            .comparing(StockTrade::getTradeDate)
            .thenComparing(StockTrade::getSide)
            .thenComparing(StockTrade::getId, Comparator.nullsLast(Comparator.<Long>naturalOrder()));

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d.MM.yyyy");

    private PositionCalculator() {
    }

    /** Satış eldeki adedi aşarsa IllegalStateException fırlatır. */
    public static List<Position> calculate(Collection<StockTrade> trades, Method method) {
        Map<String, List<StockTrade>> bySymbol = new TreeMap<>();
        trades.stream().sorted(ORDER)
                .forEach(t -> bySymbol.computeIfAbsent(t.getSymbol(), k -> new ArrayList<>()).add(t));

        List<Position> result = new ArrayList<>();
        for (Map.Entry<String, List<StockTrade>> e : bySymbol.entrySet()) {
            result.add(method == Method.FIFO ? fifo(e.getKey(), e.getValue()) : average(e.getKey(), e.getValue()));
        }
        return result;
    }

    private static Position fifo(String symbol, List<StockTrade> trades) {
        Deque<BigDecimal[]> lots = new ArrayDeque<>(); // [adet, fiyat]
        BigDecimal realized = BigDecimal.ZERO;

        for (StockTrade t : trades) {
            if (t.getSide() == TradeSide.BUY) {
                lots.addLast(new BigDecimal[]{t.getQuantity(), t.getPrice()});
                continue;
            }
            BigDecimal remaining = t.getQuantity();
            while (remaining.signum() > 0) {
                BigDecimal[] head = lots.peekFirst();
                if (head == null) {
                    throw oversell(symbol, t);
                }
                BigDecimal take = head[0].min(remaining);
                realized = realized.add(t.getPrice().subtract(head[1]).multiply(take));
                head[0] = head[0].subtract(take);
                remaining = remaining.subtract(take);
                if (head[0].signum() == 0) {
                    lots.pollFirst();
                }
            }
        }

        BigDecimal qty = BigDecimal.ZERO;
        BigDecimal cost = BigDecimal.ZERO;
        List<Lot> left = new ArrayList<>();
        for (BigDecimal[] l : lots) {
            qty = qty.add(l[0]);
            cost = cost.add(l[0].multiply(l[1]));
            left.add(new Lot(l[0], l[1]));
        }
        BigDecimal avg = qty.signum() > 0 ? cost.divide(qty, 8, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        return new Position(symbol, qty, avg, cost, realized, left);
    }

    private static Position average(String symbol, List<StockTrade> trades) {
        BigDecimal qty = BigDecimal.ZERO;
        BigDecimal cost = BigDecimal.ZERO;
        BigDecimal realized = BigDecimal.ZERO;

        for (StockTrade t : trades) {
            if (t.getSide() == TradeSide.BUY) {
                cost = cost.add(t.getQuantity().multiply(t.getPrice()));
                qty = qty.add(t.getQuantity());
                continue;
            }
            if (t.getQuantity().compareTo(qty) > 0) {
                throw oversell(symbol, t);
            }
            BigDecimal avg = cost.divide(qty, 8, RoundingMode.HALF_UP);
            realized = realized.add(t.getPrice().subtract(avg).multiply(t.getQuantity()));
            cost = cost.subtract(avg.multiply(t.getQuantity()));
            qty = qty.subtract(t.getQuantity());
            if (qty.signum() == 0) {
                cost = BigDecimal.ZERO;
            }
        }

        BigDecimal avg = qty.signum() > 0 ? cost.divide(qty, 8, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        return new Position(symbol, qty, avg, cost, realized, List.of());
    }

    private static IllegalStateException oversell(String symbol, StockTrade t) {
        return new IllegalStateException(symbol + " için " + t.getTradeDate().format(DATE)
                + " tarihli satış eldeki adedi aşıyor. Önce ilgili alışı gir.");
    }
}
