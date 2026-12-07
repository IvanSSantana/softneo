package com.softneo.erp.controller;

import com.softneo.erp.dto.requests.PessoaSaveRequest;
import com.softneo.erp.dto.responses.PaginaResponse;
import com.softneo.erp.dto.responses.PessoaResponse;
import com.softneo.erp.service.PessoaService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin(origins = {
        "http://localhost:5500",
        "http://127.0.0.1:5500"
})
@RestController
@RequestMapping("/api/v1/pessoas")
public class PessoaController {

    private final PessoaService personService;

    public PessoaController(PessoaService personService) {
        this.personService = personService;
    }

    @GetMapping
    public ResponseEntity<PaginaResponse<PessoaResponse>> findAll(
            @PageableDefault(size = 10, sort = "nome", direction = Sort.Direction.ASC) Pageable pageable
    ) {
        return ResponseEntity.ok(personService.findPage(pageable));
    }

    @GetMapping("/opcoes")
    public ResponseEntity<List<PessoaResponse>> findOptions() {
        return ResponseEntity.ok(personService.findOptions());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PessoaResponse> findById(@PathVariable long id) {
        return ResponseEntity.ok(personService.findById(id));
    }

    @PostMapping
    public ResponseEntity<PessoaResponse> create(
            @Valid @RequestBody PessoaSaveRequest request
    ) {
        PessoaResponse response = personService.save(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<PessoaResponse> update(
            @PathVariable long id,
            @Valid @RequestBody PessoaSaveRequest request
    ) {
        return ResponseEntity.ok(personService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        personService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
