package com.softneo.erp.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.Objects;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "transacao",
        indexes = {
                @Index(name = "idx_transacao_tipo_data", columnList = "tipo,data_transacao"),
                @Index(name = "idx_transacao_filial", columnList = "filial_id"),
                @Index(name = "idx_transacao_regiao", columnList = "estado_filial,cidade_filial")
        }
)
@Getter
@Setter
@NoArgsConstructor
public class Transacao {

  public Transacao(
          Pessoa cliente,
          Pessoa vendedor,
          Boolean tipo,
          Instant dataTransacao
  ) {
    this.cliente = cliente;
    this.vendedor = vendedor;
    this.tipo = tipo;
    this.dataTransacao = dataTransacao;
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "cliente_id", nullable = false)
  private Pessoa cliente;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "vendedor_id", nullable = false)
  private Pessoa vendedor;

  // true = venda | false = compra
  @Column(nullable = false)
  private Boolean tipo;

  @Column(name = "data_transacao", nullable = false)
  private Instant dataTransacao;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "filial_id")
  private Filial filial;

  @Column(name = "cidade_filial", length = 100)
  private String cidadeFilial;

  @Column(name = "estado_filial", length = 2)
  private String estadoFilial;

  public void setFilial(Filial filial) {
    if (this.filial != null
            && filial != null
            && Objects.equals(this.filial.getId(), filial.getId())) {
      this.filial = filial;
      return;
    }

    this.filial = filial;
    this.cidadeFilial = filial == null ? null : filial.getEndereco().getCidade();
    this.estadoFilial = filial == null ? null : filial.getEndereco().getEstado();
  }

  @OneToMany(
          mappedBy = "transacao",
          cascade = CascadeType.ALL,
          orphanRemoval = true
  )
  @OrderBy("id ASC")
  private List<ItemTransacao> itens = new ArrayList<>();

  public void addItem(ItemTransacao item) {
    itens.add(item);
    item.setTransacao(this);
  }

  public void removeItem(ItemTransacao item) {
    if (itens.remove(item)) {
      item.setTransacao(null);
    }
  }
}