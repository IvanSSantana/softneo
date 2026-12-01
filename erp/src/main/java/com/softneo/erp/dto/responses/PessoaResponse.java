package com.softneo.erp.dto.responses;

import com.softneo.erp.enums.NaturezaPessoa;

public record PessoaResponse(
        Long id,
        String nome,
        String contato,
        NaturezaPessoa natureza
) {}
