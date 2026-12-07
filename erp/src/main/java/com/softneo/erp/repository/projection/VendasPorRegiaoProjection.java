package com.softneo.erp.repository.projection;

import java.math.BigDecimal;

public interface VendasPorRegiaoProjection {
    String getRegiao();
    String getEstado();
    String getCidade();
    Long getQuantidadeVendas();
    BigDecimal getTotalVendas();
}
