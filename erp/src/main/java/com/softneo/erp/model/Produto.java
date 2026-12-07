package com.softneo.erp.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
@Table(name = "produto")
public class Produto {
  private static final Pattern DIACRITICS_PATTERN = Pattern.compile("\\p{M}+");

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private long id;

  @Column(nullable = false, length = 100)
  private String nome;

  @Column(name = "nome_normalizado", nullable = false)
  private String nomeNormalizado;

  @PrePersist
  @PreUpdate
  public void updateNormalizedFields() {
      this.nomeNormalizado = normalize(this.nome);
  }

  private String normalize(String text) {
    String normalizedName = Normalizer.normalize(text, Normalizer.Form.NFD);

    return DIACRITICS_PATTERN.matcher(normalizedName)
            .replaceAll("")
            .toUpperCase(Locale.ROOT)
            .trim();
  }

  @Column(nullable = true, length = 255)
  private String descricao;

  @Column(nullable = false, precision = 10, scale = 2)
  private BigDecimal preco;

  @Column(nullable = false)
  private Integer quantidade = 0;
}
