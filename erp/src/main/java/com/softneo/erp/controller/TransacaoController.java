package com.softneo.erp.controller;

import com.softneo.erp.dto.requests.TransacaoSaveRequest;
import com.softneo.erp.dto.responses.PaginaResponse;
import com.softneo.erp.dto.responses.TransacaoResponse;
import com.softneo.erp.service.TransacaoService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@CrossOrigin(origins = {
        "http://localhost:5500",
        "http://127.0.0.1:5500"
})
@RequestMapping("/api/v1/transacoes")
public class TransacaoController {

    private final TransacaoService transactionService;

    public TransacaoController(TransacaoService transactionService) {
        this.transactionService = transactionService;
    }

    @GetMapping
    public ResponseEntity<PaginaResponse<TransacaoResponse>> findAll(
            @PageableDefault(size = 10, sort = "dataTransacao", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(transactionService.findPage(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TransacaoResponse> findById(@PathVariable long id) {
        return ResponseEntity.ok(transactionService.findById(id));
    }

    @PostMapping
    public ResponseEntity<TransacaoResponse> create(
            @Valid @RequestBody TransacaoSaveRequest request
    ) {
        TransacaoResponse response = transactionService.save(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<TransacaoResponse> update(
            @PathVariable long id,
            @Valid @RequestBody TransacaoSaveRequest request
    ) {
        return ResponseEntity.ok(transactionService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        transactionService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
