package com.softneo.erp.service;

import com.softneo.erp.dto.responses.VendasPorRegiaoPontoResponse;
import com.softneo.erp.dto.responses.VendasPorRegiaoResponse;
import com.softneo.erp.enums.AgrupamentoRegiao;
import com.softneo.erp.exception.RegraDeNegocioException;
import com.softneo.erp.repository.TransacaoRepository;
import com.softneo.erp.repository.projection.VendasPorRegiaoProjection;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
public class VendasPorRegiaoService {

    private static final ZoneId FUSO_ERP = ZoneId.of("America/Sao_Paulo");
    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final TransacaoRepository transacaoRepository;

    public VendasPorRegiaoService(TransacaoRepository transacaoRepository) {
        this.transacaoRepository = transacaoRepository;
    }

    @Transactional(readOnly = true)
    public VendasPorRegiaoResponse findSalesByRegion(
            LocalDate inicio,
            LocalDate fim,
            AgrupamentoRegiao agrupamento
    ) {
        if (fim.isBefore(inicio)) {
            throw new RegraDeNegocioException(
                    "A data final deve ser igual ou posterior à data inicial."
            );
        }

        Instant inicioInclusivo = inicio.atStartOfDay(FUSO_ERP).toInstant();
        Instant fimExclusivo = fim.plusDays(1).atStartOfDay(FUSO_ERP).toInstant();

        List<VendasPorRegiaoProjection> projections = agrupamento == AgrupamentoRegiao.ESTADO
                ? transacaoRepository.findSalesGroupedByState(inicioInclusivo, fimExclusivo)
                : transacaoRepository.findSalesGroupedByCity(inicioInclusivo, fimExclusivo);

        List<VendasPorRegiaoPontoResponse> regioes = projections.stream()
                .map(this::toResponse)
                .toList();

        long quantidadeVendas = regioes.stream()
                .mapToLong(VendasPorRegiaoPontoResponse::quantidadeVendas)
                .sum();

        BigDecimal totalVendas = regioes.stream()
                .map(VendasPorRegiaoPontoResponse::totalVendas)
                .reduce(ZERO, BigDecimal::add);

        long vendasSemFilial = transacaoRepository
                .countByTipoTrueAndFilialIsNullAndDataTransacaoGreaterThanEqualAndDataTransacaoLessThan(
                        inicioInclusivo,
                        fimExclusivo
                );

        return new VendasPorRegiaoResponse(
                inicio,
                fim,
                agrupamento,
                quantidadeVendas,
                vendasSemFilial,
                totalVendas,
                regioes
        );
    }

    private VendasPorRegiaoPontoResponse toResponse(VendasPorRegiaoProjection projection) {
        return new VendasPorRegiaoPontoResponse(
                projection.getRegiao(),
                projection.getEstado(),
                projection.getCidade(),
                projection.getQuantidadeVendas(),
                projection.getTotalVendas()
        );
    }
}
