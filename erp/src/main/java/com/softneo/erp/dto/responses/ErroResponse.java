package com.softneo.erp.dto.responses;

import java.time.Instant;
import java.util.Map;

public record ErroResponse(
        Instant dataHora,
        int status,
        String erro,
        String mensagem,
        String caminho,
        Map<String, String> campos
) {}
