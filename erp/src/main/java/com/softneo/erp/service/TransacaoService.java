package com.softneo.erp.service;

import com.softneo.erp.dto.requests.ItemTransacaoSaveRequest;
import com.softneo.erp.dto.requests.TransacaoSaveRequest;
import com.softneo.erp.dto.responses.ItemTransacaoResponse;
import com.softneo.erp.dto.responses.TransacaoResponse;
import com.softneo.erp.model.ItemTransacao;
import com.softneo.erp.model.Pessoa;
import com.softneo.erp.model.Produto;
import com.softneo.erp.model.Transacao;
import com.softneo.erp.repository.TransacaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class TransacaoService {

  private final TransacaoRepository transacaoRepository;
  private final ProdutoService produtoService;
  private final PessoaService pessoaService;

  public TransacaoService(
          TransacaoRepository transacaoRepository,
          ProdutoService produtoService,
          PessoaService pessoaService
  ) {
    this.transacaoRepository = transacaoRepository;
    this.produtoService = produtoService;
    this.pessoaService = pessoaService;
  }

  @Transactional(readOnly = true)
  public List<TransacaoResponse> findAll() {
    return transacaoRepository.findAllByOrderByDataTransacaoDesc()
            .stream()
            .map(this::toResponse)
            .toList();
  }

  @Transactional(readOnly = true)
  public TransacaoResponse findById(long id) {
    return toResponse(findEntityById(id));
  }

  @Transactional
  public TransacaoResponse save(TransacaoSaveRequest request) {
    Map<Long, Produto> produtos = loadProductsFromDb(request.itens());

    Pessoa cliente = pessoaService.findEntityById(request.clienteId());
    Pessoa vendedor = pessoaService.findEntityById(request.vendedorId());

    Transacao transacao = new Transacao(
            cliente,
            vendedor,
            request.tipo(),
            Instant.now()
    );

    for (ItemTransacaoSaveRequest itemRequest : request.itens()) {
      Produto produto = produtos.get(itemRequest.produtoId());

      int impactoEstoque = calculateInventoryImpact(
              request.tipo(),
              itemRequest.quantidade()
      );

      updateInventory(produto, impactoEstoque);

      transacao.addItem(
              new ItemTransacao(
                      produto,
                      itemRequest.quantidade(),
                      itemRequest.precoUnitario()
              )
      );
    }

    Transacao transacaoSalva = transacaoRepository.save(transacao);
    return toResponse(transacaoSalva);
  }

  @Transactional
  public TransacaoResponse update(
          long id,
          TransacaoSaveRequest request
  ) {
    Transacao transacaoDb = findEntityById(id);

    Map<Long, Produto> produtos = loadProductsFromDb(request.itens());

    for (ItemTransacao itemAntigo : transacaoDb.getItens()) {
      Produto produtoAntigo = itemAntigo.getProduto();
      produtos.putIfAbsent(produtoAntigo.getId(), produtoAntigo);
    }

    Map<Long, Integer> impactosEstoque = new HashMap<>();

    for (ItemTransacao itemAntigo : transacaoDb.getItens()) {
      Long produtoId = itemAntigo.getProduto().getId();

      int impactoAnterior = calculateInventoryImpact(
              transacaoDb.getTipo(),
              itemAntigo.getQuantidade()
      );

      addInventoryImpact(impactosEstoque, produtoId, -impactoAnterior);
    }

    for (ItemTransacaoSaveRequest itemNovo : request.itens()) {
      int novoImpacto = calculateInventoryImpact(
              request.tipo(),
              itemNovo.quantidade()
      );

      addInventoryImpact(
              impactosEstoque,
              itemNovo.produtoId(),
              novoImpacto
      );
    }

    for (Map.Entry<Long, Integer> entrada : impactosEstoque.entrySet()) {
      Produto produto = produtos.get(entrada.getKey());
      updateInventory(produto, entrada.getValue());
    }

    transacaoDb.setCliente(
            pessoaService.findEntityById(request.clienteId())
    );
    transacaoDb.setVendedor(
            pessoaService.findEntityById(request.vendedorId())
    );
    transacaoDb.setTipo(request.tipo());

    atualizarItens(transacaoDb, request.itens(), produtos);

    return toResponse(transacaoRepository.save(transacaoDb));
  }

  @Transactional
  public void delete(long id) {
    Transacao transacao = findEntityById(id);

    for (ItemTransacao item : transacao.getItens()) {
      int impacto = calculateInventoryImpact(
              transacao.getTipo(),
              item.getQuantidade()
      );

      updateInventory(item.getProduto(), -impacto);
    }

    transacaoRepository.delete(transacao);
  }

  private void atualizarItens(
          Transacao transacao,
          List<ItemTransacaoSaveRequest> itensRecebidos,
          Map<Long, Produto> produtos
  ) {
    Map<Long, ItemTransacao> itensExistentes = new HashMap<>();

    for (ItemTransacao item : transacao.getItens()) {
      Long produtoId = item.getProduto().getId();
      itensExistentes.put(produtoId, item);
    }

    for (ItemTransacaoSaveRequest itemRequest : itensRecebidos) {
      Long produtoId = itemRequest.produtoId();
      ItemTransacao itemExistente = itensExistentes.remove(produtoId);

      if (itemExistente != null) {
        itemExistente.setQuantidade(itemRequest.quantidade());
        itemExistente.setPrecoUnitario(itemRequest.precoUnitario());
      } else {
        Produto produto = produtos.get(produtoId);

        transacao.addItem(
                new ItemTransacao(
                        produto,
                        itemRequest.quantidade(),
                        itemRequest.precoUnitario()
                )
        );
      }
    }

    for (ItemTransacao itemRemovido : itensExistentes.values()) {
      transacao.removeItem(itemRemovido);
    }
  }

  private Transacao findEntityById(long id) {
    return transacaoRepository.findById(id)
            .orElseThrow(() -> new RuntimeException(
                    "Transação não encontrada com o ID: " + id
            ));
  }

  private Map<Long, Produto> loadProductsFromDb(
          List<ItemTransacaoSaveRequest> itens
  ) {
    Map<Long, Produto> produtos = new LinkedHashMap<>();

    for (ItemTransacaoSaveRequest item : itens) {
      Long produtoId = item.produtoId();

      if (produtos.containsKey(produtoId)) {
        throw new IllegalArgumentException(
                "O produto de ID " + produtoId
                        + " foi informado mais de uma vez."
        );
      }

      produtos.put(
              produtoId,
              produtoService.findEntityById(produtoId)
      );
    }

    return produtos;
  }

  private int calculateInventoryImpact(Boolean tipo, int quantidade) {
    if (tipo == null) {
      throw new IllegalArgumentException(
              "O tipo da transação é obrigatório."
      );
    }

    return tipo ? -quantidade : quantidade;
  }

  private void addInventoryImpact(
          Map<Long, Integer> impactosEstoque,
          Long produtoId,
          int impacto
  ) {
    impactosEstoque.merge(produtoId, impacto, Integer::sum);
  }

  private void updateInventory(Produto produto, int impacto) {
    int estoqueFinal = produto.getQuantidade() + impacto;

    if (estoqueFinal < 0) {
      throw new IllegalArgumentException(
              "Estoque insuficiente para o produto: "
                      + produto.getNome()
                      + ". Estoque disponível: "
                      + produto.getQuantidade()
      );
    }

    produto.setQuantidade(estoqueFinal);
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

  private TransacaoResponse toResponse(Transacao transacao) {
    List<ItemTransacaoResponse> itensResponse = transacao.getItens()
            .stream()
            .map(this::toItemResponse)
            .toList();

    BigDecimal total = itensResponse.stream()
            .map(ItemTransacaoResponse::subtotal)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

    return new TransacaoResponse(
            transacao.getId(),
            transacao.getTipo(),
            transacao.getCliente().getId(),
            transacao.getCliente().getNome(),
            transacao.getVendedor().getId(),
            transacao.getVendedor().getNome(),
            transacao.getDataTransacao(),
            total,
            itensResponse
    );
  }
}
