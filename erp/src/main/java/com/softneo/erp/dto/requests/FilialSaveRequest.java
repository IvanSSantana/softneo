package com.softneo.erp.dto.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record FilialSaveRequest(

        @NotNull(message = "A pessoa jurídica responsável é obrigatória.")
        @Positive(message = "Selecione uma pessoa jurídica válida.")
        Long pessoaJuridicaId,

        @NotBlank(message = "O nome da filial é obrigatório.")
        @Size(max = 100, message = "O nome da filial deve ter no máximo 100 caracteres.")
        String nome,

        @NotBlank(message = "O logradouro é obrigatório.")
        @Size(max = 120, message = "O logradouro deve ter no máximo 120 caracteres.")
        String logradouro,

        @NotBlank(message = "O número é obrigatório. Use S/N quando não houver número.")
        @Size(max = 20, message = "O número deve ter no máximo 20 caracteres.")
        String numero,

        @Size(max = 100, message = "O complemento deve ter no máximo 100 caracteres.")
        String complemento,

        @NotBlank(message = "O bairro é obrigatório.")
        @Size(max = 100, message = "O bairro deve ter no máximo 100 caracteres.")
        String bairro,

        @NotBlank(message = "A cidade é obrigatória.")
        @Size(max = 100, message = "A cidade deve ter no máximo 100 caracteres.")
        String cidade,

        @NotBlank(message = "O estado é obrigatório.")
        @Pattern(
                regexp = "(?i)^(AC|AL|AP|AM|BA|CE|DF|ES|GO|MA|MT|MS|MG|PA|PB|PR|PE|PI|RJ|RN|RS|RO|RR|SC|SP|SE|TO)$",
                message = "Informe uma UF brasileira válida."
        )
        String estado,

        @Pattern(
                regexp = "^$|^\\d{5}-?\\d{3}$",
                message = "O CEP deve estar no formato 00000-000."
        )
        String cep
) {}
