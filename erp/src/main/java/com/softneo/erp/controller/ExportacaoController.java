package com.softneo.erp.controller;

import com.softneo.erp.service.ExportacaoService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/exportacoes")
@CrossOrigin(origins = {
        "http://localhost:5500",
        "http://127.0.0.1:5500"
})
public class ExportacaoController {

    private static final String EXCEL_CONTENT_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final ExportacaoService exportacaoService;

    public ExportacaoController(ExportacaoService exportacaoService) {
        this.exportacaoService = exportacaoService;
    }

    @GetMapping(value = "/excel", produces = EXCEL_CONTENT_TYPE)
    public ResponseEntity<byte[]> exportarExcel() {
        byte[] arquivo = exportacaoService.exportarExcel();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(EXCEL_CONTENT_TYPE));
        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename("softneo-exportacao.xlsx")
                        .build()
        );
        headers.setContentLength(arquivo.length);

        return new ResponseEntity<>(arquivo, headers, HttpStatus.OK);
    }
}
