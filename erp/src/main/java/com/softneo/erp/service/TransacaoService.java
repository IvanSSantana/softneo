package com.softneo.erp.service;

import com.softneo.erp.dto.requests.ItemTransacaoSaveRequest;
import com.softneo.erp.dto.requests.TransacaoSaveRequest;
import com.softneo.erp.dto.responses.ItemTransacaoResponse;
import com.softneo.erp.dto.responses.PaginaResponse;
import com.softneo.erp.dto.responses.TransacaoResponse;
import com.softneo.erp.exception.RegraDeNegocioException;
import com.softneo.erp.exception.RecursoNaoEncontradoException;
import com.softneo.erp.model.Filial;
import com.softneo.erp.model.ItemTransacao;
import com.softneo.erp.model.Pessoa;
import com.softneo.erp.model.Produto;
import com.softneo.erp.model.Transacao;
import com.softneo.erp.repository.TransacaoRepository;
import com.softneo.erp.util.PaginationUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class TransacaoService {

    private final TransacaoRepository transactionRepository;
    private final ProdutoService productService;
    private final PessoaService personService;
    private final FilialService branchService;

    public TransacaoService(
            TransacaoRepository transactionRepository,
            ProdutoService productService,
            PessoaService personService,
            FilialService branchService
    ) {
        this.transactionRepository = transactionRepository;
        this.productService = productService;
        this.personService = personService;
        this.branchService = branchService;
    }

    @Transactional(readOnly = true)
    public PaginaResponse<TransacaoResponse> findPage(Pageable pageable) {
        validateSort(pageable);
        Pageable stablePageable = PaginationUtils.withStableSort(pageable);

        Page<Transacao> page = transactionRepository.findAll(stablePageable);
        List<Long> ids = page.getContent()
                .stream()
                .map(Transacao::getId)
                .toList();

        if (ids.isEmpty()) {
            return PaginaResponse.from(page.map(this::toResponse));
        }

        Map<Long, Transacao> detailedTransactions = transactionRepository
                .findWithDetailsByIdIn(ids)
                .stream()
                .collect(Collectors.toMap(Transacao::getId, Function.identity()));

        List<TransacaoResponse> content = ids.stream()
                .map(detailedTransactions::get)
                .map(this::toResponse)
                .toList();

        Page<TransacaoResponse> responsePage = new PageImpl<>(
                content,
                stablePageable,
                page.getTotalElements()
        );

        return PaginaResponse.from(responsePage);
    }

    private void validateSort(Pageable pageable) {
        for (Sort.Order order : pageable.getSort()) {
            if (!List.of("id", "dataTransacao", "tipo").contains(order.getProperty())) {
                throw new IllegalArgumentException("Ordenação não permitida para transações.");
            }
        }
    }

    @Transactional(readOnly = true)
    public TransacaoResponse findById(long id) {
        return toResponse(findTransactionEntityById(id));
    }

    @Transactional
    public TransacaoResponse save(TransacaoSaveRequest request) {
        Map<Long, Produto> products = loadProductsFromDb(request.itens());
        Pessoa customer = personService.findEntityById(request.clienteId());
        Pessoa seller = personService.findEntityById(request.vendedorId());
        Filial branch = findBranchForTransaction(request.filialId(), request.tipo());

        Transacao transaction = new Transacao(
                customer,
                seller,
                request.tipo(),
                Instant.now()
        );
        transaction.setFilial(branch);

        for (ItemTransacaoSaveRequest itemRequest : request.itens()) {
            Produto product = products.get(itemRequest.produtoId());
            int inventoryImpact = calculateInventoryImpact(
                    request.tipo(),
                    itemRequest.quantidade()
            );

            updateInventory(product, inventoryImpact);
            transaction.addItem(new ItemTransacao(
                    product,
                    itemRequest.quantidade(),
                    itemRequest.precoUnitario()
            ));
        }

        return toResponse(transactionRepository.save(transaction));
    }

    @Transactional
    public TransacaoResponse update(long id, TransacaoSaveRequest request) {
        Transacao transaction = findTransactionEntityById(id);
        Map<Long, Produto> products = loadProductsFromDb(request.itens());

        for (ItemTransacao previousItem : transaction.getItens()) {
            Produto previousProduct = previousItem.getProduto();
            products.putIfAbsent(previousProduct.getId(), previousProduct);
        }

        Map<Long, Integer> inventoryImpacts = new HashMap<>();

        for (ItemTransacao previousItem : transaction.getItens()) {
            Long productId = previousItem.getProduto().getId();
            int previousImpact = calculateInventoryImpact(
                    transaction.getTipo(),
                    previousItem.getQuantidade()
            );
            addInventoryImpact(inventoryImpacts, productId, -previousImpact);
        }

        for (ItemTransacaoSaveRequest newItem : request.itens()) {
            int newImpact = calculateInventoryImpact(
                    request.tipo(),
                    newItem.quantidade()
            );
            addInventoryImpact(inventoryImpacts, newItem.produtoId(), newImpact);
        }

        for (Map.Entry<Long, Integer> entry : inventoryImpacts.entrySet()) {
            updateInventory(products.get(entry.getKey()), entry.getValue());
        }

        transaction.setCliente(personService.findEntityById(request.clienteId()));
        transaction.setVendedor(personService.findEntityById(request.vendedorId()));
        transaction.setTipo(request.tipo());
        transaction.setFilial(findBranchForTransaction(request.filialId(), request.tipo()));
        updateItems(transaction, request.itens(), products);

        return toResponse(transactionRepository.save(transaction));
    }

    @Transactional
    public void delete(long id) {
        Transacao transaction = findTransactionEntityById(id);

        for (ItemTransacao item : transaction.getItens()) {
            int inventoryImpact = calculateInventoryImpact(
                    transaction.getTipo(),
                    item.getQuantidade()
            );
            updateInventory(item.getProduto(), -inventoryImpact);
        }

        transactionRepository.delete(transaction);
    }

    private void updateItems(
            Transacao transaction,
            List<ItemTransacaoSaveRequest> receivedItems,
            Map<Long, Produto> products
    ) {
        Map<Long, ItemTransacao> existingItems = new HashMap<>();

        for (ItemTransacao item : transaction.getItens()) {
            existingItems.put(item.getProduto().getId(), item);
        }

        for (ItemTransacaoSaveRequest itemRequest : receivedItems) {
            Long productId = itemRequest.produtoId();
            ItemTransacao existingItem = existingItems.remove(productId);

            if (existingItem != null) {
                existingItem.setQuantidade(itemRequest.quantidade());
                existingItem.setPrecoUnitario(itemRequest.precoUnitario());
            } else {
                transaction.addItem(new ItemTransacao(
                        products.get(productId),
                        itemRequest.quantidade(),
                        itemRequest.precoUnitario()
                ));
            }
        }

        for (ItemTransacao removedItem : existingItems.values()) {
            transaction.removeItem(removedItem);
        }
    }

    private Filial findBranchForTransaction(Long branchId, Boolean type) {
        if (Boolean.TRUE.equals(type) && branchId == null) {
            throw new RegraDeNegocioException(
                    "Selecione a filial responsável pela venda."
            );
        }

        return branchId == null ? null : branchService.findEntityById(branchId);
    }

    private Transacao findTransactionEntityById(long id) {
        return transactionRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Transação não encontrada com o ID: " + id
                ));
    }

    private Map<Long, Produto> loadProductsFromDb(List<ItemTransacaoSaveRequest> items) {
        Map<Long, Produto> products = new LinkedHashMap<>();

        for (ItemTransacaoSaveRequest item : items) {
            Long productId = item.produtoId();

            if (products.containsKey(productId)) {
                throw new IllegalArgumentException(
                        "O produto de ID " + productId + " foi informado mais de uma vez."
                );
            }

            products.put(productId, productService.findEntityById(productId));
        }

        return products;
    }

    private int calculateInventoryImpact(Boolean type, int quantity) {
        if (type == null) {
            throw new IllegalArgumentException("O tipo da transação é obrigatório.");
        }

        return type ? -quantity : quantity;
    }

    private void addInventoryImpact(
            Map<Long, Integer> inventoryImpacts,
            Long productId,
            int impact
    ) {
        inventoryImpacts.merge(productId, impact, Integer::sum);
    }

    private void updateInventory(Produto product, int impact) {
        int finalStock = product.getQuantidade() + impact;

        if (finalStock < 0) {
            throw new RegraDeNegocioException(
                    "Estoque insuficiente para o produto: " + product.getNome()
                            + ". Estoque disponível: " + product.getQuantidade()
            );
        }

        product.setQuantidade(finalStock);
    }

    private ItemTransacaoResponse toItemResponse(ItemTransacao item) {
        BigDecimal subtotal = item.getPrecoUnitario()
                .multiply(BigDecimal.valueOf(item.getQuantidade()));

        return new ItemTransacaoResponse(
                item.getId(),
                item.getProduto().getId(),
                item.getProduto().getNome(),
                item.getQuantidade(),
                item.getPrecoUnitario(),
                subtotal
        );
    }

    private TransacaoResponse toResponse(Transacao transaction) {
        List<ItemTransacaoResponse> items = transaction.getItens()
                .stream()
                .map(this::toItemResponse)
                .toList();

        BigDecimal total = items.stream()
                .map(ItemTransacaoResponse::subtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new TransacaoResponse(
                transaction.getId(),
                transaction.getTipo(),
                transaction.getCliente().getId(),
                transaction.getCliente().getNome(),
                transaction.getVendedor().getId(),
                transaction.getVendedor().getNome(),
                transaction.getFilial() == null ? null : transaction.getFilial().getId(),
                transaction.getFilial() == null ? null : transaction.getFilial().getNome(),
                transaction.getCidadeFilial(),
                transaction.getEstadoFilial(),
                transaction.getDataTransacao(),
                total,
                items
        );
    }
}
