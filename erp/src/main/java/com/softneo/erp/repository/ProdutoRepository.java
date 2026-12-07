package com.softneo.erp.repository;

import com.softneo.erp.model.Produto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProdutoRepository extends JpaRepository<Produto, Long> {
    Page<Produto> findByNomeNormalizadoContaining(String normalizedName, Pageable pageable);
    List<Produto> findAllByOrderByNomeAsc();
}
