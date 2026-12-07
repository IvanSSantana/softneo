package com.softneo.erp.service;

import com.softneo.erp.dto.requests.PessoaSaveRequest;
import com.softneo.erp.dto.responses.PaginaResponse;
import com.softneo.erp.dto.responses.PessoaResponse;
import com.softneo.erp.enums.NaturezaPessoa;
import com.softneo.erp.exception.RegraDeNegocioException;
import com.softneo.erp.exception.RecursoNaoEncontradoException;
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

@Service
public class PessoaService {

    private final PessoaRepository personRepository;
    private final TransacaoRepository transactionRepository;
    private final FilialRepository filialRepository;

    public PessoaService(
            PessoaRepository personRepository,
            TransacaoRepository transactionRepository,
            FilialRepository filialRepository
    ) {
        this.personRepository = personRepository;
        this.transactionRepository = transactionRepository;
        this.filialRepository = filialRepository;
    }

    @Transactional(readOnly = true)
    public PaginaResponse<PessoaResponse> findPage(Pageable pageable) {
        validateSort(pageable);
        Pageable stablePageable = PaginationUtils.withStableSort(pageable);

        return PaginaResponse.from(
                personRepository.findAll(stablePageable).map(this::toResponse)
        );
    }

    @Transactional(readOnly = true)
    public List<PessoaResponse> findOptions() {
        return personRepository.findAllByOrderByNomeAsc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private void validateSort(Pageable pageable) {
        for (Sort.Order order : pageable.getSort()) {
            if (!List.of("id", "nome").contains(order.getProperty())) {
                throw new IllegalArgumentException("Ordenação não permitida para pessoas.");
            }
        }
    }

    @Transactional(readOnly = true)
    public PessoaResponse findById(long id) {
        return toResponse(findPersonEntityById(id));
    }

    @Transactional(readOnly = true)
    public Pessoa findEntityById(long id) {
        return findPersonEntityById(id);
    }

    @Transactional
    public PessoaResponse save(PessoaSaveRequest request) {
        Pessoa person = new Pessoa();
        person.setNome(request.nome().trim());
        person.setContato(request.contato() == null ? null : request.contato().trim());
        person.setNatureza(request.natureza());

        return toResponse(personRepository.save(person));
    }

    @Transactional
    public PessoaResponse update(long id, PessoaSaveRequest request) {
        Pessoa existingPerson = findPersonEntityById(id);
        if (request.natureza() != NaturezaPessoa.JURIDICA
                && filialRepository.existsByPessoaJuridica_Id(id)) {
            throw new RegraDeNegocioException(
                    "A pessoa possui filiais cadastradas e não pode deixar de ser pessoa jurídica."
            );
        }

        existingPerson.setNome(request.nome().trim());
        existingPerson.setContato(request.contato() == null ? null : request.contato().trim());
        existingPerson.setNatureza(request.natureza());

        return toResponse(personRepository.save(existingPerson));
    }

    @Transactional
    public void delete(long id) {
        Pessoa person = findPersonEntityById(id);
        boolean usedAsCustomer = transactionRepository.existsByCliente_Id(id);
        boolean usedAsSeller = transactionRepository.existsByVendedor_Id(id);

        if (filialRepository.existsByPessoaJuridica_Id(id)) {
            throw new RegraDeNegocioException(
                    "A pessoa possui filiais cadastradas. Remova ou transfira as filiais antes de excluí-la."
            );
        }

        if (usedAsCustomer || usedAsSeller) {
            throw new RegraDeNegocioException(
                    "Existem transações vinculadas à pessoa de ID: " + id
                            + ". Exclua ou altere essas transações antes de remover a pessoa."
            );
        }

        personRepository.delete(person);
    }

    private Pessoa findPersonEntityById(long id) {
        return personRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Pessoa não encontrada com o ID: " + id
                ));
    }

    private PessoaResponse toResponse(Pessoa person) {
        return new PessoaResponse(
                person.getId(),
                person.getNome(),
                person.getContato(),
                person.getNatureza()
        );
    }
}
