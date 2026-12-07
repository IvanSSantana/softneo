package com.softneo.erp.dto.responses;

import java.math.BigDecimal;

public record VendasPorRegiaoPontoResponse(
        String regiao,
        String estado,
        String cidade,
        Long quantidadeVendas,
        BigDecimal totalVendas
) {}
