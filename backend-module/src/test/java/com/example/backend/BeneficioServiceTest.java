package com.example.backend;

import com.example.backend.dto.BeneficioDto;
import com.example.backend.dto.TransferRequest;
import com.example.backend.entity.Beneficio;
import com.example.backend.exception.BeneficioNotFoundException;
import com.example.backend.exception.InsufficientBalanceException;
import com.example.backend.repository.BeneficioRepository;
import com.example.backend.service.BeneficioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BeneficioServiceTest {

    @Mock
    private BeneficioRepository repo;

    @InjectMocks
    private BeneficioService service;

    private Beneficio beneficioA;
    private Beneficio beneficioB;

    @BeforeEach
    void setup() {
        beneficioA = new Beneficio("A", "Desc A", new BigDecimal("1000.00"), true);
        beneficioA.setId(1L);
        beneficioA.setVersion(0L);

        beneficioB = new Beneficio("B", "Desc B", new BigDecimal("500.00"), true);
        beneficioB.setId(2L);
        beneficioB.setVersion(0L);
    }

    // ── findAll ────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("findAll deve retornar lista de DTOs")
    void findAll_returnsList() {
        when(repo.findAll()).thenReturn(List.of(beneficioA, beneficioB));
        List<BeneficioDto> result = service.findAll();
        assertThat(result).hasSize(2);
        assertThat(result.get(0).getNome()).isEqualTo("A");
    }

    // ── findById ───────────────────────────────────────────────────────────────

    @Test
    @DisplayName("findById deve retornar DTO quando ID existe")
    void findById_found() {
        when(repo.findById(1L)).thenReturn(Optional.of(beneficioA));
        BeneficioDto dto = service.findById(1L);
        assertThat(dto.getNome()).isEqualTo("A");
        assertThat(dto.getValor()).isEqualByComparingTo("1000.00");
    }

    @Test
    @DisplayName("findById deve lançar BeneficioNotFoundException quando ID não existe")
    void findById_notFound() {
        when(repo.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.findById(99L))
                .isInstanceOf(BeneficioNotFoundException.class)
                .hasMessageContaining("99");
    }

    // ── create ─────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("create deve persistir e retornar DTO com ID")
    void create_persistsAndReturns() {
        BeneficioDto dto = new BeneficioDto();
        dto.setNome("Novo");
        dto.setValor(new BigDecimal("200.00"));

        Beneficio saved = new Beneficio("Novo", null, new BigDecimal("200.00"), true);
        saved.setId(10L);

        when(repo.save(any())).thenReturn(saved);

        BeneficioDto result = service.create(dto);
        assertThat(result.getId()).isEqualTo(10L);
        assertThat(result.getNome()).isEqualTo("Novo");
    }

    // ── delete ─────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("delete deve lançar BeneficioNotFoundException quando ID não existe")
    void delete_notFound() {
        when(repo.existsById(99L)).thenReturn(false);
        assertThatThrownBy(() -> service.delete(99L))
                .isInstanceOf(BeneficioNotFoundException.class);
        verify(repo, never()).deleteById(any());
    }

    // ── transfer ───────────────────────────────────────────────────────────────

    @Test
    @DisplayName("transfer deve mover valor corretamente")
    void transfer_success() {
        when(repo.findByIdWithLock(1L)).thenReturn(Optional.of(beneficioA));
        when(repo.findByIdWithLock(2L)).thenReturn(Optional.of(beneficioB));
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        TransferRequest req = new TransferRequest();
        req.setFromId(1L);
        req.setToId(2L);
        req.setAmount(new BigDecimal("300.00"));

        service.transfer(req);

        assertThat(beneficioA.getValor()).isEqualByComparingTo("700.00");
        assertThat(beneficioB.getValor()).isEqualByComparingTo("800.00");
        verify(repo, times(2)).save(any());
    }

    @Test
    @DisplayName("transfer deve lançar InsufficientBalanceException quando saldo insuficiente")
    void transfer_insufficientBalance() {
        when(repo.findByIdWithLock(1L)).thenReturn(Optional.of(beneficioA));
        when(repo.findByIdWithLock(2L)).thenReturn(Optional.of(beneficioB));

        TransferRequest req = new TransferRequest();
        req.setFromId(1L);
        req.setToId(2L);
        req.setAmount(new BigDecimal("9999.00"));

        assertThatThrownBy(() -> service.transfer(req))
                .isInstanceOf(InsufficientBalanceException.class)
                .hasMessageContaining("Saldo insuficiente");

        // nenhum save deve ter ocorrido
        verify(repo, never()).save(any());
    }

    @Test
    @DisplayName("transfer deve lançar IllegalArgumentException quando origem == destino")
    void transfer_sameId() {
        TransferRequest req = new TransferRequest();
        req.setFromId(1L);
        req.setToId(1L);
        req.setAmount(new BigDecimal("100.00"));

        assertThatThrownBy(() -> service.transfer(req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("distintos");
    }

    @Test
    @DisplayName("transfer deve lançar BeneficioNotFoundException quando origem não existe")
    void transfer_originNotFound() {
        when(repo.findByIdWithLock(1L)).thenReturn(Optional.empty());

        TransferRequest req = new TransferRequest();
        req.setFromId(1L);
        req.setToId(2L);
        req.setAmount(new BigDecimal("100.00"));

        assertThatThrownBy(() -> service.transfer(req))
                .isInstanceOf(BeneficioNotFoundException.class);
    }
}
