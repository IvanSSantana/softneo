package com.softneo.erp.service;

import com.softneo.erp.dto.requests.PessoaSaveRequest;
import com.softneo.erp.dto.responses.PessoaResponse;
import com.softneo.erp.model.Pessoa;
import com.softneo.erp.repository.PessoaRepository;
import com.softneo.erp.repository.TransacaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PessoaService {

  private final PessoaRepository pessoaRepository;
  private final TransacaoRepository transacaoRepository;

  public PessoaService(
          PessoaRepository pessoaRepository,
          TransacaoRepository transacaoRepository
  ) {
    this.pessoaRepository = pessoaRepository;
    this.transacaoRepository = transacaoRepository;
  }

  @Transactional(readOnly = true)
  public List<PessoaResponse> findAll() {
    return pessoaRepository.findAllByOrderByNomeAsc()
            .stream()
            .map(this::toResponse)
            .toList();
  }

  @Transactional(readOnly = true)
  public PessoaResponse findById(long id) {
    return toResponse(findEntityById(id));
  }

  @Transactional(readOnly = true)
  public Pessoa findEntityById(long id) {
    return pessoaRepository.findById(id)
            .orElseThrow(() -> new RuntimeException(
                    "Pessoa não encontrada com o ID: " + id
            ));
  }

  @Transactional
  public PessoaResponse save(PessoaSaveRequest request) {
    Pessoa pessoa = new Pessoa();

    pessoa.setNome(request.nome().trim());
    pessoa.setContato(request.contato().trim());
    pessoa.setNatureza(request.natureza());

    return toResponse(pessoaRepository.save(pessoa));
  }

  @Transactional
  public PessoaResponse update(long id, PessoaSaveRequest request) {
    Pessoa pessoa = findEntityById(id);

    pessoa.setNome(request.nome().trim());
    pessoa.setContato(request.contato().trim());
    pessoa.setNatureza(request.natureza());

    return toResponse(pessoaRepository.save(pessoa));
  }

  @Transactional
  public void delete(long id) {
    Pessoa pessoa = findEntityById(id);

    boolean usadaComoCliente = transacaoRepository.existsByCliente_Id(id);
    boolean usadaComoVendedor = transacaoRepository.existsByVendedor_Id(id);

    if (usadaComoCliente || usadaComoVendedor) {
      throw new RuntimeException("Existem transações com a pessoa de ID: " + id);
    }

    pessoaRepository.delete(pessoa);
  }

  private PessoaResponse toResponse(Pessoa pessoa) {
    return new PessoaResponse(
            pessoa.getId(),
            pessoa.getNome(),
            pessoa.getContato(),
            pessoa.getNatureza()
    );
  }
}
