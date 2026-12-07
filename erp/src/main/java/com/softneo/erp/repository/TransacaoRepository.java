package com.softneo.erp.repository;

import com.softneo.erp.model.Transacao;
import com.softneo.erp.repository.projection.FluxoCaixaProjection;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TransacaoRepository extends JpaRepository<Transacao, Long> {

  @EntityGraph(attributePaths = {
          "cliente",
          "vendedor",
          "filial",
          "itens",
          "itens.produto"
  })
  List<Transacao> findAllByOrderByDataTransacaoDesc();

  @Query("""
    SELECT DISTINCT t
    FROM Transacao t
    LEFT JOIN FETCH t.cliente
    LEFT JOIN FETCH t.vendedor
    LEFT JOIN FETCH t.filial
    LEFT JOIN FETCH t.itens item
    LEFT JOIN FETCH item.produto
    WHERE t.id IN :ids
    """)
  List<Transacao> findWithDetailsByIdIn(@Param("ids") Collection<Long> ids);

  @Override
  @EntityGraph(attributePaths = {
          "cliente",
          "vendedor",
          "filial",
          "itens",
          "itens.produto"
  })
  Optional<Transacao> findById(Long id);

  @Query("""
    SELECT
        t.dataTransacao AS dataTransacao,
        t.tipo AS tipo,
        SUM(i.quantidade * i.precoUnitario) AS total
    FROM Transacao t
    JOIN t.itens i
    WHERE t.dataTransacao >= :inicio
      AND t.dataTransacao < :fim
    GROUP BY t.dataTransacao, t.tipo
    ORDER BY t.dataTransacao
    """)
  List<FluxoCaixaProjection> findCashFlowData(
          @Param("inicio") Instant start,
          @Param("fim") Instant end
  );

  boolean existsByCliente_Id(long id);
  boolean existsByVendedor_Id(long id);

  boolean existsByFilial_Id(Long filialId);

  long countByTipoTrueAndFilialIsNullAndDataTransacaoGreaterThanEqualAndDataTransacaoLessThan(
          Instant inicio,
          Instant fim
  );

  @Query("""
    SELECT
        t.estadoFilial AS regiao,
        t.estadoFilial AS estado,
        '' AS cidade,
        COUNT(DISTINCT t.id) AS quantidadeVendas,
        SUM(item.quantidade * item.precoUnitario) AS totalVendas
    FROM Transacao t
    JOIN t.itens item
    WHERE t.tipo = true
      AND t.estadoFilial IS NOT NULL
      AND t.dataTransacao >= :inicio
      AND t.dataTransacao < :fim
    GROUP BY t.estadoFilial
    ORDER BY SUM(item.quantidade * item.precoUnitario) DESC, t.estadoFilial ASC
    """)
  List<com.softneo.erp.repository.projection.VendasPorRegiaoProjection> findSalesGroupedByState(
          @Param("inicio") Instant inicio,
          @Param("fim") Instant fim
  );

  @Query("""
    SELECT
        CONCAT(CONCAT(t.cidadeFilial, ' - '), t.estadoFilial) AS regiao,
        t.estadoFilial AS estado,
        t.cidadeFilial AS cidade,
        COUNT(DISTINCT t.id) AS quantidadeVendas,
        SUM(item.quantidade * item.precoUnitario) AS totalVendas
    FROM Transacao t
    JOIN t.itens item
    WHERE t.tipo = true
      AND t.estadoFilial IS NOT NULL
      AND t.cidadeFilial IS NOT NULL
      AND t.dataTransacao >= :inicio
      AND t.dataTransacao < :fim
    GROUP BY t.estadoFilial, t.cidadeFilial
    ORDER BY SUM(item.quantidade * item.precoUnitario) DESC, t.estadoFilial ASC, t.cidadeFilial ASC
    """)
  List<com.softneo.erp.repository.projection.VendasPorRegiaoProjection> findSalesGroupedByCity(
          @Param("inicio") Instant inicio,
          @Param("fim") Instant fim
  );
}