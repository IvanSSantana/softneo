package com.softneo.erp.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "filial",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_filial_pessoa_nome",
                columnNames = {"pessoa_juridica_id", "nome"}
        )
)
@Getter
@Setter
@NoArgsConstructor
public class Filial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pessoa_juridica_id", nullable = false)
    private Pessoa pessoaJuridica;

    @Column(nullable = false, length = 100)
    private String nome;

    @Embedded
    private Endereco endereco;
}
