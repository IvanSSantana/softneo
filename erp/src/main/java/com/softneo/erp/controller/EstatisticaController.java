package com.softneo.erp.controller;

import com.softneo.erp.dto.responses.FluxoCaixaResponse;
import com.softneo.erp.dto.responses.VendasPorRegiaoResponse;
import com.softneo.erp.enums.AgrupamentoRegiao;
import com.softneo.erp.enums.PeriodoFluxoCaixaGrafico;
import com.softneo.erp.service.FluxoCaixaService;
import com.softneo.erp.service.VendasPorRegiaoService;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;

@CrossOrigin(origins = {
        "http://localhost:5500",
        "http://127.0.0.1:5500"
})
@RestController
@RequestMapping("/api/v1/indicadores")
public class EstatisticaController {

  private final FluxoCaixaService cashFlowService;
  private final VendasPorRegiaoService regionalSalesService;

  public EstatisticaController(
          FluxoCaixaService cashFlowService,
          VendasPorRegiaoService regionalSalesService
  ) {
    this.cashFlowService = cashFlowService;
    this.regionalSalesService = regionalSalesService;
  }

  @GetMapping("/fluxo-caixa")
  public FluxoCaixaResponse findCashFlow(

          @RequestParam(name = "periodo")
          PeriodoFluxoCaixaGrafico period,

          @RequestParam(name = "dataReferencia")
          @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          Instant referenceDate

  ) {
    return cashFlowService.findCashFlow(
            period,
            referenceDate
    );
  }

  @GetMapping("/vendas-por-regiao")
  public VendasPorRegiaoResponse findSalesByRegion(
          @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
          @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
          @RequestParam(defaultValue = "ESTADO") AgrupamentoRegiao agrupamento
  ) {
    return regionalSalesService.findSalesByRegion(inicio, fim, agrupamento);
  }
}
