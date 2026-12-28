package com.harcama.service;

import com.harcama.config.AppTime;
import com.harcama.service.PositionCalculator.Method;
import com.harcama.service.PositionCalculator.Position;
import com.harcama.service.PriceService.Quote;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/** Pozisyonları güncel fiyatlarla birleştirip kâr/zarar özetini üretir. */
@Service
public class PortfolioService {

    /** price ve pnl fiyat alınamadıysa null olur. */
    public record Row(Position position, BigDecimal price, String priceText,
                      BigDecimal pnl, String pnlText, String pctText) {
    }

    public record PortfolioView(List<Row> rows, boolean hasPrices, int missing,
                                BigDecimal unrealized, String unrealizedText, String unrealizedPctText,
                                String marketValueText, String openCostText,
                                BigDecimal realized, String realizedText, String asOf) {
    }

    private static final DateTimeFormatter HOUR = DateTimeFormatter.ofPattern("HH:mm");

    private final StockService stocks;
    private final PriceService prices;

    public PortfolioService(StockService stocks, PriceService prices) {
        this.stocks = stocks;
        this.prices = prices;
    }

    public PortfolioView build(Method method) {
        List<Position> positions = stocks.openPositions();
        Set<String> open = positions.stream()
                .filter(p -> p.quantity().signum() > 0)
                .map(Position::symbol)
                .collect(Collectors.toCollection(TreeSet::new));
        Map<String, Quote> quotes = open.isEmpty() ? Map.of() : prices.quotes(open);

        List<Row> rows = new ArrayList<>();
        BigDecimal openCost = BigDecimal.ZERO;
        BigDecimal marketValue = BigDecimal.ZERO;
        BigDecimal costWithPrice = BigDecimal.ZERO;
        BigDecimal realized = BigDecimal.ZERO;
        int missing = 0;
        Instant asOf = null;

        for (Position p : positions) {
            realized = realized.add(p.realizedPnl());
            Quote q = quotes.get(p.symbol());

            if (p.quantity().signum() <= 0) {
                rows.add(new Row(p, null, null, null, null, null));
                continue;
            }
            openCost = openCost.add(p.totalCost());

            if (q == null) {
                missing++;
                rows.add(new Row(p, null, null, null, null, null));
                continue;
            }
            BigDecimal mv = p.quantity().multiply(q.price());
            BigDecimal pnl = mv.subtract(p.totalCost());
            BigDecimal pct = p.totalCost().signum() > 0
                    ? pnl.multiply(BigDecimal.valueOf(100)).divide(p.totalCost(), 2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            marketValue = marketValue.add(mv);
            costWithPrice = costWithPrice.add(p.totalCost());
            if (asOf == null || q.at().isAfter(asOf)) {
                asOf = q.at();
            }
            rows.add(new Row(p, q.price(), Fmt.num(q.price(), 2),
                    pnl, Fmt.signedMoney(pnl), Fmt.signedPercent(pct)));
        }

        boolean hasPrices = costWithPrice.signum() > 0;
        BigDecimal unrealized = marketValue.subtract(costWithPrice);
        BigDecimal unrealizedPct = hasPrices
                ? unrealized.multiply(BigDecimal.valueOf(100)).divide(costWithPrice, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        String asOfText = asOf == null ? null
                : ZonedDateTime.ofInstant(asOf, AppTime.ZONE).format(HOUR);

        return new PortfolioView(rows, hasPrices, missing,
                unrealized, Fmt.signedMoney(unrealized), Fmt.signedPercent(unrealizedPct),
                Fmt.money(marketValue), Fmt.money(openCost),
                realized, Fmt.signedMoney(realized), asOfText);
    }
}
