package com.softneo.erp.repository;

import com.softneo.erp.model.Filial;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FilialRepository extends JpaRepository<Filial, Long> {

    @Override
    @EntityGraph(attributePaths = "pessoaJuridica")
    Page<Filial> findAll(Pageable pageable);

    @EntityGraph(attributePaths = "pessoaJuridica")
    Page<Filial> findByPessoaJuridica_Id(Long pessoaJuridicaId, Pageable pageable);

    @EntityGraph(attributePaths = "pessoaJuridica")
    List<Filial> findAllByOrderByNomeAsc();

    @EntityGraph(attributePaths = "pessoaJuridica")
    List<Filial> findAllByPessoaJuridica_IdOrderByNomeAsc(Long pessoaJuridicaId);

    boolean existsByPessoaJuridica_Id(Long pessoaJuridicaId);
}
