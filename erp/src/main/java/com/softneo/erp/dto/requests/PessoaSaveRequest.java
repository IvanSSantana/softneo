package com.softneo.erp.dto.requests;

import com.softneo.erp.enums.NaturezaPessoa;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PessoaSaveRequest(

        @NotBlank(message = "O nome é obrigatório.")
        @Size(min = 3, max = 100, message = "O nome deve ter entre 3 e 100 caracteres.")
        String nome,

        @Size(max = 150, message = "O contato deve ter no máximo 150 caracteres.")
        String contato,

        @NotNull(message = "A natureza da pessoa é obrigatória.")
        NaturezaPessoa natureza
) {}