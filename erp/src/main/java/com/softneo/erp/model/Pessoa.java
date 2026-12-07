package com.softneo.erp.model;

import com.softneo.erp.enums.NaturezaPessoa;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "pessoa")
@Getter
@Setter
@NoArgsConstructor
public class Pessoa {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 100)
  private String nome;

  @Column(length = 150)
  private String contato;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 15)
  private NaturezaPessoa natureza;

  @OneToMany(mappedBy = "pessoaJuridica", fetch = FetchType.LAZY)
  private List<Filial> filiais = new ArrayList<>();
}