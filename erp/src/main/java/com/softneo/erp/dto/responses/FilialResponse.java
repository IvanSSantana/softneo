package com.softneo.erp.dto.responses;

public record FilialResponse(
        Long id,
        Long pessoaJuridicaId,
        String pessoaJuridicaNome,
        String nome,
        String logradouro,
        String numero,
        String complemento,
        String bairro,
        String cidade,
        String estado,
        String cep
) {}
