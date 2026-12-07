package com.softneo.erp.dto.responses;

import com.softneo.erp.enums.AgrupamentoRegiao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record VendasPorRegiaoResponse(
        LocalDate inicio,
        LocalDate fim,
        AgrupamentoRegiao agrupamento,
        Long quantidadeVendas,
        Long vendasSemFilial,
        BigDecimal totalVendas,
        List<VendasPorRegiaoPontoResponse> regioes
) {}
