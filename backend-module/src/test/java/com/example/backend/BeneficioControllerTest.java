package com.example.backend;

import com.example.backend.dto.BeneficioDto;
import com.example.backend.dto.TransferRequest;
import com.example.backend.exception.BeneficioNotFoundException;
import com.example.backend.exception.InsufficientBalanceException;
import com.example.backend.service.BeneficioService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = com.example.backend.controller.BeneficioController.class)
class BeneficioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper mapper;

    @MockBean
    private BeneficioService service;

    // ── GET /api/v1/beneficios ─────────────────────────────────────────────────

    @Test
    @DisplayName("GET /api/v1/beneficios → 200 com lista")
    void getAll_returns200() throws Exception {
        BeneficioDto dto = dto(1L, "A", "1000.00");
        when(service.findAll()).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/v1/beneficios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nome").value("A"))
                .andExpect(jsonPath("$[0].valor").value(1000.00));
    }

    // ── GET /api/v1/beneficios/{id} ────────────────────────────────────────────

    @Test
    @DisplayName("GET /api/v1/beneficios/{id} → 200 quando encontrado")
    void getById_found() throws Exception {
        when(service.findById(1L)).thenReturn(dto(1L, "A", "1000.00"));

        mockMvc.perform(get("/api/v1/beneficios/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nome").value("A"));
    }

    @Test
    @DisplayName("GET /api/v1/beneficios/{id} → 404 quando não encontrado")
    void getById_notFound() throws Exception {
        when(service.findById(99L)).thenThrow(new BeneficioNotFoundException(99L));

        mockMvc.perform(get("/api/v1/beneficios/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("99")));
    }

    // ── POST /api/v1/beneficios ────────────────────────────────────────────────

    @Test
    @DisplayName("POST /api/v1/beneficios → 201 com payload válido")
    void create_returns201() throws Exception {
        BeneficioDto input = dto(null, "Novo", "200.00");
        BeneficioDto saved = dto(5L,   "Novo", "200.00");
        when(service.create(any())).thenReturn(saved);

        mockMvc.perform(post("/api/v1/beneficios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(input)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    @DisplayName("POST /api/v1/beneficios → 400 quando nome está em branco")
    void create_invalidPayload_returns400() throws Exception {
        BeneficioDto input = dto(null, "", "200.00");

        mockMvc.perform(post("/api/v1/beneficios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(input)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.nome").exists());
    }

    // ── PUT /api/v1/beneficios/{id} ────────────────────────────────────────────

    @Test
    @DisplayName("PUT /api/v1/beneficios/{id} → 200 com atualização")
    void update_returns200() throws Exception {
        BeneficioDto updated = dto(1L, "Atualizado", "999.00");
        when(service.update(eq(1L), any())).thenReturn(updated);

        mockMvc.perform(put("/api/v1/beneficios/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(updated)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Atualizado"));
    }

    // ── DELETE /api/v1/beneficios/{id} ────────────────────────────────────────

    @Test
    @DisplayName("DELETE /api/v1/beneficios/{id} → 204")
    void delete_returns204() throws Exception {
        doNothing().when(service).delete(1L);

        mockMvc.perform(delete("/api/v1/beneficios/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("DELETE /api/v1/beneficios/{id} → 404 quando não encontrado")
    void delete_notFound() throws Exception {
        doThrow(new BeneficioNotFoundException(99L)).when(service).delete(99L);

        mockMvc.perform(delete("/api/v1/beneficios/99"))
                .andExpect(status().isNotFound());
    }

    // ── POST /api/v1/beneficios/transfer ──────────────────────────────────────

    @Test
    @DisplayName("POST /transfer → 204 com transferência válida")
    void transfer_returns204() throws Exception {
        doNothing().when(service).transfer(any());

        TransferRequest req = new TransferRequest();
        req.setFromId(1L);
        req.setToId(2L);
        req.setAmount(new BigDecimal("100.00"));

        mockMvc.perform(post("/api/v1/beneficios/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("POST /transfer → 422 quando saldo insuficiente")
    void transfer_insufficientBalance() throws Exception {
        doThrow(new InsufficientBalanceException(
                new BigDecimal("100.00"), new BigDecimal("9999.00")))
                .when(service).transfer(any());

        TransferRequest req = new TransferRequest();
        req.setFromId(1L);
        req.setToId(2L);
        req.setAmount(new BigDecimal("9999.00"));

        mockMvc.perform(post("/api/v1/beneficios/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(
                        org.hamcrest.Matchers.containsString("Saldo insuficiente")));
    }

    @Test
    @DisplayName("POST /transfer → 400 quando amount é nulo")
    void transfer_missingAmount() throws Exception {
        TransferRequest req = new TransferRequest();
        req.setFromId(1L);
        req.setToId(2L);
        // amount ausente

        mockMvc.perform(post("/api/v1/beneficios/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    // ── Helper ─────────────────────────────────────────────────────────────────

    private BeneficioDto dto(Long id, String nome, String valor) {
        BeneficioDto d = new BeneficioDto();
        d.setId(id);
        d.setNome(nome);
        d.setValor(new BigDecimal(valor));
        d.setAtivo(true);
        d.setVersion(0L);
        return d;
    }
}
