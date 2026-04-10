package com.example.backend.service;

import com.example.backend.dto.BeneficioDto;
import com.example.backend.dto.TransferRequest;
import com.example.backend.entity.Beneficio;
import com.example.backend.exception.BeneficioNotFoundException;
import com.example.backend.exception.InsufficientBalanceException;
import com.example.backend.repository.BeneficioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class BeneficioService {

    private final BeneficioRepository repo;

    public BeneficioService(BeneficioRepository repo) {
        this.repo = repo;
    }

    // ── CRUD ───────────────────────────────────────────────────────────────────

    public List<BeneficioDto> findAll() {
        return repo.findAll().stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    public BeneficioDto findById(Long id) {
        return toDto(findOrThrow(id));
    }

    @Transactional
    public BeneficioDto create(BeneficioDto dto) {
        Beneficio b = new Beneficio(
                dto.getNome(),
                dto.getDescricao(),
                dto.getValor(),
                dto.getAtivo() != null ? dto.getAtivo() : Boolean.TRUE
        );
        return toDto(repo.save(b));
    }

    @Transactional
    public BeneficioDto update(Long id, BeneficioDto dto) {
        Beneficio b = findOrThrow(id);
        b.setNome(dto.getNome());
        b.setDescricao(dto.getDescricao());
        b.setValor(dto.getValor());
        if (dto.getAtivo() != null) {
            b.setAtivo(dto.getAtivo());
        }
        return toDto(repo.save(b));
    }

    @Transactional
    public void delete(Long id) {
        if (!repo.existsById(id)) {
            throw new BeneficioNotFoundException(id);
        }
        repo.deleteById(id);
    }

    // ── Transferência ──────────────────────────────────────────────────────────

    /**
     * Transfere {@code amount} de {@code fromId} para {@code toId}.
     *
     * <p>Correções aplicadas em relação ao código original do EJB:</p>
     * <ul>
     *   <li>Validação: IDs distintos e amount positivo</li>
     *   <li>Verificação de saldo antes da operação</li>
     *   <li>Pessimistic Write Lock para serializar acessos concorrentes</li>
     *   <li>Lock adquirido sempre na ordem menor-ID primeiro (evita deadlock)</li>
     *   <li>{@code @Transactional} garante rollback em qualquer exceção</li>
     *   <li>{@code @Version} na entidade garante Optimistic Locking como
     *       segunda camada de proteção</li>
     * </ul>
     */
    @Transactional
    public void transfer(TransferRequest req) {
        Long fromId = req.getFromId();
        Long toId   = req.getToId();

        // ── 1. Validações de negócio ──────────────────────────────────────────
        if (fromId.equals(toId)) {
            throw new IllegalArgumentException("Origem e destino devem ser benefícios distintos.");
        }

        // ── 2. Adquire locks em ordem crescente de ID para evitar deadlock ────
        Long firstId  = Math.min(fromId, toId);
        Long secondId = Math.max(fromId, toId);

        Beneficio first  = repo.findByIdWithLock(firstId)
                .orElseThrow(() -> new BeneficioNotFoundException(firstId));
        Beneficio second = repo.findByIdWithLock(secondId)
                .orElseThrow(() -> new BeneficioNotFoundException(secondId));

        Beneficio from = fromId.equals(firstId) ? first : second;
        Beneficio to   = toId.equals(firstId)   ? first : second;

        // ── 3. Verifica saldo ─────────────────────────────────────────────────
        if (from.getValor().compareTo(req.getAmount()) < 0) {
            throw new InsufficientBalanceException(from.getValor(), req.getAmount());
        }

        // ── 4. Efetua a transferência ─────────────────────────────────────────
        from.setValor(from.getValor().subtract(req.getAmount()));
        to.setValor(to.getValor().add(req.getAmount()));

        repo.save(from);
        repo.save(to);
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private Beneficio findOrThrow(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new BeneficioNotFoundException(id));
    }

    private BeneficioDto toDto(Beneficio b) {
        BeneficioDto dto = new BeneficioDto();
        dto.setId(b.getId());
        dto.setNome(b.getNome());
        dto.setDescricao(b.getDescricao());
        dto.setValor(b.getValor());
        dto.setAtivo(b.getAtivo());
        dto.setVersion(b.getVersion());
        return dto;
    }
}
