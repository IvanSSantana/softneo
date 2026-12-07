package com.softneo.erp.controller;

import com.softneo.erp.dto.requests.FilialSaveRequest;
import com.softneo.erp.dto.responses.FilialResponse;
import com.softneo.erp.dto.responses.PaginaResponse;
import com.softneo.erp.service.FilialService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/filiais")
@CrossOrigin(origins = {
        "http://localhost:5500",
        "http://127.0.0.1:5500"
})
public class FilialController {

    private final FilialService filialService;

    public FilialController(FilialService filialService) {
        this.filialService = filialService;
    }

    @GetMapping
    public ResponseEntity<PaginaResponse<FilialResponse>> findAll(
            @RequestParam(required = false) Long pessoaJuridicaId,
            @PageableDefault(size = 10, sort = "nome", direction = Sort.Direction.ASC)
            Pageable pageable
    ) {
        return ResponseEntity.ok(filialService.findPage(pessoaJuridicaId, pageable));
    }

    @GetMapping("/opcoes")
    public ResponseEntity<List<FilialResponse>> findOptions(
            @RequestParam(required = false) Long pessoaJuridicaId
    ) {
        return ResponseEntity.ok(filialService.findOptions(pessoaJuridicaId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<FilialResponse> findById(@PathVariable long id) {
        return ResponseEntity.ok(filialService.findById(id));
    }

    @PostMapping
    public ResponseEntity<FilialResponse> create(
            @Valid @RequestBody FilialSaveRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(filialService.save(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<FilialResponse> update(
            @PathVariable long id,
            @Valid @RequestBody FilialSaveRequest request
    ) {
        return ResponseEntity.ok(filialService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        filialService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
