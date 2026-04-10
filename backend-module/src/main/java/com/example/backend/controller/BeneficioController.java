package com.example.backend.controller;

import com.example.backend.dto.BeneficioDto;
import com.example.backend.dto.TransferRequest;
import com.example.backend.service.BeneficioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/beneficios")
@CrossOrigin(origins = "*")
@Tag(name = "Benefícios", description = "CRUD de benefícios e transferência de valores")
public class BeneficioController {

    private final BeneficioService service;

    public BeneficioController(BeneficioService service) {
        this.service = service;
    }

    // ── GET /api/v1/beneficios ─────────────────────────────────────────────────

    @GetMapping
    @Operation(summary = "Lista todos os benefícios")
    @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso")
    public ResponseEntity<List<BeneficioDto>> listAll() {
        return ResponseEntity.ok(service.findAll());
    }

    // ── GET /api/v1/beneficios/{id} ────────────────────────────────────────────

    @GetMapping("/{id}")
    @Operation(summary = "Busca benefício por ID")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Benefício encontrado"),
        @ApiResponse(responseCode = "404", description = "Benefício não encontrado")
    })
    public ResponseEntity<BeneficioDto> findById(
            @Parameter(description = "ID do benefício") @PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    // ── POST /api/v1/beneficios ────────────────────────────────────────────────

    @PostMapping
    @Operation(summary = "Cria novo benefício")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Benefício criado"),
        @ApiResponse(responseCode = "400", description = "Dados inválidos")
    })
    public ResponseEntity<BeneficioDto> create(@Valid @RequestBody BeneficioDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(dto));
    }

    // ── PUT /api/v1/beneficios/{id} ────────────────────────────────────────────

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza benefício existente")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Benefício atualizado"),
        @ApiResponse(responseCode = "404", description = "Benefício não encontrado"),
        @ApiResponse(responseCode = "400", description = "Dados inválidos")
    })
    public ResponseEntity<BeneficioDto> update(
            @PathVariable Long id,
            @Valid @RequestBody BeneficioDto dto) {
        return ResponseEntity.ok(service.update(id, dto));
    }

    // ── DELETE /api/v1/beneficios/{id} ────────────────────────────────────────

    @DeleteMapping("/{id}")
    @Operation(summary = "Remove benefício por ID")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Benefício removido"),
        @ApiResponse(responseCode = "404", description = "Benefício não encontrado")
    })
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    // ── POST /api/v1/beneficios/transfer ──────────────────────────────────────

    @PostMapping("/transfer")
    @Operation(
        summary = "Transfere valor entre dois benefícios",
        description = "Operação atômica e segura: valida saldo, usa pessimistic locking e rollback automático em caso de erro."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Transferência realizada com sucesso"),
        @ApiResponse(responseCode = "400", description = "Parâmetros inválidos"),
        @ApiResponse(responseCode = "404", description = "Benefício não encontrado"),
        @ApiResponse(responseCode = "409", description = "Conflito de concorrência — tente novamente"),
        @ApiResponse(responseCode = "422", description = "Saldo insuficiente")
    })
    public ResponseEntity<Void> transfer(@Valid @RequestBody TransferRequest req) {
        service.transfer(req);
        return ResponseEntity.noContent().build();
    }
}
