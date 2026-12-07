package com.softneo.erp.service;

import com.softneo.erp.dto.responses.FluxoCaixaPontoResponse;
import com.softneo.erp.dto.responses.FluxoCaixaResponse;
import com.softneo.erp.enums.PeriodoFluxoCaixaGrafico;
import com.softneo.erp.repository.TransacaoRepository;
import com.softneo.erp.repository.projection.FluxoCaixaProjection;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class FluxoCaixaService {

    private static final Locale LOCALE = Locale.forLanguageTag("pt-BR");
    private static final ZoneId ZONE_ID = ZoneId.of("America/Sao_Paulo");
    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final TransacaoRepository transactionRepository;

    public FluxoCaixaService(TransacaoRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    @Transactional(readOnly = true)
    public FluxoCaixaResponse findCashFlow(
            PeriodoFluxoCaixaGrafico period,
            Instant referenceDate
    ) {
        Instant start = calculateStart(period, referenceDate);
        Instant end = calculateEnd(period, start);

        List<FluxoCaixaProjection> transactions = transactionRepository
                .findCashFlowData(start, end);

        Map<Instant, CashFlowValues> groupedByDate = initializeGroupingByDate(
                period,
                start,
                end
        );

        for (FluxoCaixaProjection transaction : transactions) {
            Instant transactionDate = transaction.getDataTransacao();
            Instant groupDate = getGroupDate(period, transactionDate);
            CashFlowValues values = groupedByDate.get(groupDate);

            if (values == null) {
                continue;
            }

            BigDecimal amount = transaction.getTotal() == null
                    ? ZERO
                    : transaction.getTotal();

            if (Boolean.TRUE.equals(transaction.getTipo())) {
                values.entries = values.entries.add(amount);
            } else if (Boolean.FALSE.equals(transaction.getTipo())) {
                values.outflows = values.outflows.add(amount);
            } else {
                throw new IllegalStateException(
                        "Foi encontrada uma transação sem tipo definido."
                );
            }
        }

        List<FluxoCaixaPontoResponse> points = new ArrayList<>();
        BigDecimal accumulatedBalance = ZERO;

        for (Map.Entry<Instant, CashFlowValues> entry : groupedByDate.entrySet()) {
            Instant date = entry.getKey();
            BigDecimal entries = entry.getValue().entries;
            BigDecimal outflows = entry.getValue().outflows;

            accumulatedBalance = accumulatedBalance.add(entries).subtract(outflows);

            points.add(new FluxoCaixaPontoResponse(
                    date,
                    generateLabel(period, date),
                    entries,
                    outflows,
                    accumulatedBalance
            ));
        }

        BigDecimal totalEntries = points.stream()
                .map(FluxoCaixaPontoResponse::entradas)
                .reduce(ZERO, BigDecimal::add);

        BigDecimal totalOutflows = points.stream()
                .map(FluxoCaixaPontoResponse::saidas)
                .reduce(ZERO, BigDecimal::add);

        BigDecimal periodBalance = totalEntries.subtract(totalOutflows);

        return new FluxoCaixaResponse(
                period,
                start,
                end,
                totalEntries,
                totalOutflows,
                periodBalance,
                points
        );
    }

    private Instant calculateStart(
            PeriodoFluxoCaixaGrafico period,
            Instant referenceDate
    ) {
        ZonedDateTime date = referenceDate.atZone(ZONE_ID);

        ZonedDateTime start = switch (period) {
            case SEMANA -> date
                    .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                    .truncatedTo(ChronoUnit.DAYS);
            case MES -> date
                    .withDayOfMonth(1)
                    .truncatedTo(ChronoUnit.DAYS);
            case ANO -> date
                    .withDayOfYear(1)
                    .truncatedTo(ChronoUnit.DAYS);
        };

        return start.toInstant();
    }

    private Instant calculateEnd(PeriodoFluxoCaixaGrafico period, Instant start) {
        ZonedDateTime localStart = start.atZone(ZONE_ID);

        ZonedDateTime end = switch (period) {
            case SEMANA -> localStart.plusWeeks(1);
            case MES -> localStart.plusMonths(1);
            case ANO -> localStart.plusYears(1);
        };

        return end.toInstant();
    }

    private Map<Instant, CashFlowValues> initializeGroupingByDate(
            PeriodoFluxoCaixaGrafico period,
            Instant start,
            Instant end
    ) {
        Map<Instant, CashFlowValues> groupedByDate = new LinkedHashMap<>();
        ZonedDateTime current = start.atZone(ZONE_ID);
        ZonedDateTime limit = end.atZone(ZONE_ID);

        while (current.isBefore(limit)) {
            groupedByDate.put(current.toInstant(), new CashFlowValues());
            current = period == PeriodoFluxoCaixaGrafico.ANO
                    ? current.plusMonths(1)
                    : current.plusDays(1);
        }

        return groupedByDate;
    }

    private Instant getGroupDate(PeriodoFluxoCaixaGrafico period, Instant date) {
        ZonedDateTime localDate = date.atZone(ZONE_ID).truncatedTo(ChronoUnit.DAYS);

        if (period == PeriodoFluxoCaixaGrafico.ANO) {
            localDate = localDate.withDayOfMonth(1);
        }

        return localDate.toInstant();
    }

    private String generateLabel(PeriodoFluxoCaixaGrafico period, Instant date) {
        ZonedDateTime localDate = date.atZone(ZONE_ID);

        return switch (period) {
            case SEMANA -> localDate
                    .format(DateTimeFormatter.ofPattern("EEE", LOCALE))
                    .toUpperCase(LOCALE);
            case MES -> localDate.format(DateTimeFormatter.ofPattern("dd"));
            case ANO -> localDate
                    .format(DateTimeFormatter.ofPattern("MMM", LOCALE))
                    .replace(".", "")
                    .toUpperCase(LOCALE);
        };
    }

    private static class CashFlowValues {
        private BigDecimal entries = ZERO;
        private BigDecimal outflows = ZERO;
    }
}
