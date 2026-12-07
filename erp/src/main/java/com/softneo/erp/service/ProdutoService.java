package com.softneo.erp.service;

import com.softneo.erp.dto.requests.ProdutoSaveRequest;
import com.softneo.erp.dto.responses.PaginaResponse;
import com.softneo.erp.dto.responses.ProdutoResponse;
import com.softneo.erp.exception.RecursoNaoEncontradoException;
import com.softneo.erp.model.Produto;
import com.softneo.erp.repository.ProdutoRepository;
import com.softneo.erp.util.PaginationUtils;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class ProdutoService {

    private final ProdutoRepository productRepository;

    public ProdutoService(ProdutoRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public PaginaResponse<ProdutoResponse> findPage(String name, Pageable pageable) {
        validateSort(pageable);
        Pageable stablePageable = PaginationUtils.withStableSort(pageable);

        var page = name == null || name.isBlank()
                ? productRepository.findAll(stablePageable)
                : productRepository.findByNomeNormalizadoContaining(
                        name.trim().toUpperCase(Locale.ROOT),
                        stablePageable
                );

        return PaginaResponse.from(page.map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public List<ProdutoResponse> findOptions() {
        return productRepository.findAllByOrderByNomeAsc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private void validateSort(Pageable pageable) {
        for (Sort.Order order : pageable.getSort()) {
            if (!List.of("id", "nome", "preco", "quantidade").contains(order.getProperty())) {
                throw new IllegalArgumentException("Ordenação não permitida para produtos.");
            }
        }
    }

    @Transactional(readOnly = true)
    public ProdutoResponse findById(long id) {
        return toResponse(findProductEntityById(id));
    }

    Produto findEntityById(long id) {
        return findProductEntityById(id);
    }

    @Transactional
    public ProdutoResponse save(ProdutoSaveRequest request) {
        Produto product = new Produto();
        product.setNome(request.nome());
        product.setDescricao(request.descricao());
        product.setPreco(request.preco());
        product.setQuantidade(request.quantidade());

        return toResponse(productRepository.save(product));
    }

    @Transactional
    public ProdutoResponse update(long id, ProdutoSaveRequest request) {
        Produto existingProduct = findProductEntityById(id);
        existingProduct.setNome(request.nome());
        existingProduct.setDescricao(request.descricao());
        existingProduct.setPreco(request.preco());
        existingProduct.setQuantidade(request.quantidade());

        return toResponse(productRepository.save(existingProduct));
    }

    @Transactional
    public void delete(long id) {
        productRepository.delete(findProductEntityById(id));
    }

    private Produto findProductEntityById(long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Produto não encontrado com o ID: " + id
                ));
    }

    private ProdutoResponse toResponse(Produto product) {
        return new ProdutoResponse(
                product.getId(),
                product.getNome(),
                product.getDescricao(),
                product.getPreco(),
                product.getQuantidade()
        );
    }
}
