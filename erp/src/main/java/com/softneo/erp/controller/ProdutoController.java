package com.softneo.erp.controller;

import com.softneo.erp.dto.requests.ProdutoSaveRequest;
import com.softneo.erp.dto.responses.PaginaResponse;
import com.softneo.erp.dto.responses.ProdutoResponse;
import com.softneo.erp.service.ProdutoService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin(origins = {
        "http://localhost:5500",
        "http://127.0.0.1:5500"
})
@RestController
@RequestMapping("/api/v1/produtos")
public class ProdutoController {

    private final ProdutoService productService;

    public ProdutoController(ProdutoService productService) {
        this.productService = productService;
    }

    @GetMapping
    public ResponseEntity<PaginaResponse<ProdutoResponse>> findAll(
            @RequestParam(name = "nome", required = false) String name,
            @PageableDefault(size = 10, sort = "nome", direction = Sort.Direction.ASC) Pageable pageable
    ) {
        return ResponseEntity.ok(productService.findPage(name, pageable));
    }

    @GetMapping("/opcoes")
    public ResponseEntity<List<ProdutoResponse>> findOptions() {
        return ResponseEntity.ok(productService.findOptions());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProdutoResponse> findById(@PathVariable long id) {
        return ResponseEntity.ok(productService.findById(id));
    }

    @PostMapping
    public ResponseEntity<ProdutoResponse> create(@Valid @RequestBody ProdutoSaveRequest request) {
        ProdutoResponse newProduct = productService.save(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(newProduct);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProdutoResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody ProdutoSaveRequest request
    ) {
        return ResponseEntity.ok(productService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        productService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
