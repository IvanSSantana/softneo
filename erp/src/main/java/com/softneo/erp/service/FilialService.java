package com.softneo.erp.service;

import com.softneo.erp.dto.requests.FilialSaveRequest;
import com.softneo.erp.dto.responses.FilialResponse;
import com.softneo.erp.dto.responses.PaginaResponse;
import com.softneo.erp.enums.NaturezaPessoa;
import com.softneo.erp.exception.RegraDeNegocioException;
import com.softneo.erp.exception.RecursoNaoEncontradoException;
import com.softneo.erp.model.Endereco;
import com.softneo.erp.model.Filial;
import com.softneo.erp.model.Pessoa;
import com.softneo.erp.repository.FilialRepository;
import com.softneo.erp.repository.PessoaRepository;
import com.softneo.erp.repository.TransacaoRepository;
import com.softneo.erp.util.PaginationUtils;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class FilialService {

    private final FilialRepository filialRepository;
    private final PessoaRepository pessoaRepository;
    private final TransacaoRepository transacaoRepository;

    public FilialService(
            FilialRepository filialRepository,
            PessoaRepository pessoaRepository,
            TransacaoRepository transacaoRepository
    ) {
        this.filialRepository = filialRepository;
        this.pessoaRepository = pessoaRepository;
        this.transacaoRepository = transacaoRepository;
    }

    @Transactional(readOnly = true)
    public PaginaResponse<FilialResponse> findPage(Long pessoaJuridicaId, Pageable pageable) {
        validateSort(pageable);
        Pageable stablePageable = PaginationUtils.withStableSort(pageable);

        var page = pessoaJuridicaId == null
                ? filialRepository.findAll(stablePageable)
                : filialRepository.findByPessoaJuridica_Id(
                        pessoaJuridicaId,
                        stablePageable
                );

        return PaginaResponse.from(page.map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public List<FilialResponse> findOptions(Long pessoaJuridicaId) {
        List<Filial> filiais = pessoaJuridicaId == null
                ? filialRepository.findAllByOrderByNomeAsc()
                : filialRepository.findAllByPessoaJuridica_IdOrderByNomeAsc(pessoaJuridicaId);

        return filiais.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public FilialResponse findById(long id) {
        return toResponse(findFilialEntityById(id));
    }

    @Transactional(readOnly = true)
    public Filial findEntityById(long id) {
        return findFilialEntityById(id);
    }

    @Transactional
    public FilialResponse save(FilialSaveRequest request) {
        Filial filial = new Filial();
        applyRequest(filial, request);
        return toResponse(filialRepository.save(filial));
    }

    @Transactional
    public FilialResponse update(long id, FilialSaveRequest request) {
        Filial filial = findFilialEntityById(id);
        applyRequest(filial, request);
        return toResponse(filialRepository.save(filial));
    }

    @Transactional
    public void delete(long id) {
        Filial filial = findFilialEntityById(id);

        if (transacaoRepository.existsByFilial_Id(id)) {
            throw new RegraDeNegocioException(
                    "A filial possui transações vinculadas e não pode ser excluída. "
                            + "Altere as transações antes de removê-la."
            );
        }

        filialRepository.delete(filial);
    }

    private void applyRequest(Filial filial, FilialSaveRequest request) {
        if (filial.getId() != null
                && filial.getPessoaJuridica() != null
                && !filial.getPessoaJuridica().getId().equals(request.pessoaJuridicaId())
                && transacaoRepository.existsByFilial_Id(filial.getId())) {
            throw new RegraDeNegocioException(
                    "Uma filial vinculada a transações não pode ser transferida para outra pessoa jurídica."
            );
        }

        Pessoa pessoaJuridica = findPessoaJuridica(request.pessoaJuridicaId());

        filial.setPessoaJuridica(pessoaJuridica);
        filial.setNome(request.nome().trim());
        filial.setEndereco(new Endereco(
                request.logradouro().trim(),
                request.numero().trim(),
                normalizeOptional(request.complemento()),
                request.bairro().trim(),
                request.cidade().trim(),
                request.estado().trim().toUpperCase(Locale.ROOT),
                normalizeOptional(request.cep())
        ));
    }

    private Pessoa findPessoaJuridica(Long id) {
        Pessoa pessoa = pessoaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Pessoa não encontrada com o ID: " + id
                ));

        if (pessoa.getNatureza() != NaturezaPessoa.JURIDICA) {
            throw new RegraDeNegocioException(
                    "Somente pessoas jurídicas podem possuir filiais."
            );
        }

        return pessoa;
    }

    private Filial findFilialEntityById(long id) {
        return filialRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Filial não encontrada com o ID: " + id
                ));
    }

    private String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private void validateSort(Pageable pageable) {
        for (Sort.Order order : pageable.getSort()) {
            if (!List.of(
                    "id",
                    "nome",
                    "endereco.cidade",
                    "endereco.estado",
                    "pessoaJuridica.nome"
            ).contains(order.getProperty())) {
                throw new IllegalArgumentException("Ordenação não permitida para filiais.");
            }
        }
    }

    private FilialResponse toResponse(Filial filial) {
        Endereco endereco = filial.getEndereco();

        return new FilialResponse(
                filial.getId(),
                filial.getPessoaJuridica().getId(),
                filial.getPessoaJuridica().getNome(),
                filial.getNome(),
                endereco.getLogradouro(),
                endereco.getNumero(),
                endereco.getComplemento(),
                endereco.getBairro(),
                endereco.getCidade(),
                endereco.getEstado(),
                endereco.getCep()
        );
    }
}
