package com.softneo.erp.controller;

import com.softneo.erp.dto.requests.PessoaSaveRequest;
import com.softneo.erp.dto.responses.PessoaResponse;
import com.softneo.erp.service.PessoaService;
import jakarta.validation.Valid;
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

  private final PessoaService pessoaService;

  public PessoaController(PessoaService pessoaService) {
    this.pessoaService = pessoaService;
  }

  @GetMapping
  public ResponseEntity<List<PessoaResponse>> findAll() {
    return ResponseEntity.ok(pessoaService.findAll());
  }

  @GetMapping("/{id}")
  public ResponseEntity<PessoaResponse> findById(@PathVariable long id) {
    return ResponseEntity.ok(pessoaService.findById(id));
  }

  @PostMapping
  public ResponseEntity<PessoaResponse> create(
          @Valid @RequestBody PessoaSaveRequest request
  ) {
    PessoaResponse response = pessoaService.save(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  @PutMapping("/{id}")
  public ResponseEntity<PessoaResponse> update(
          @PathVariable long id,
          @Valid @RequestBody PessoaSaveRequest request
  ) {
    return ResponseEntity.ok(pessoaService.update(id, request));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(@PathVariable long id) {
    pessoaService.delete(id);
    return ResponseEntity.noContent().build();
  }
}