package com.example.ejb;

import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;

/**
 * Serviço EJB para operações de Beneficio.
 *
 * <h3>Correções aplicadas ao método {@code transfer}:</h3>
 * <ol>
 *   <li><b>Validação de argumentos</b> – amount deve ser positivo; IDs não podem ser
 *       iguais nem nulos.</li>
 *   <li><b>Verificação de existência</b> – lança {@link IllegalArgumentException}
 *       se algum dos registros não for encontrado.</li>
 *   <li><b>Verificação de saldo</b> – impede que o valor de origem fique negativo.</li>
 *   <li><b>Pessimistic Write Lock</b> – {@code LockModeType.PESSIMISTIC_WRITE} garante
 *       exclusividade no banco enquanto a transação está aberta, evitando Lost Update
 *       em cenários concorrentes.</li>
 *   <li><b>Rollback automático</b> – qualquer exceção checked ou unchecked propaga a
 *       exceção; o container EJB faz rollback da transação pois o método lança
 *       {@link jakarta.ejb.EJBException} / runtime exception.</li>
 *   <li><b>Optimistic Locking via {@code @Version}</b> – a entidade {@link Beneficio}
 *       possui campo {@code version} anotado com {@code @Version}; se houver update
 *       concorrente após o lock ser liberado o JPA lança
 *       {@link jakarta.persistence.OptimisticLockException}, abortando a transação.</li>
 * </ol>
 */
@Stateless
public class BeneficioEjbService {

    @PersistenceContext
    private EntityManager em;

    /**
     * Transfere {@code amount} do benefício {@code fromId} para o {@code toId}.
     *
     * @param fromId id da origem  (não pode ser nulo)
     * @param toId   id do destino (não pode ser nulo, diferente de fromId)
     * @param amount valor a transferir (deve ser &gt; 0)
     * @throws IllegalArgumentException se algum argumento for inválido ou entidade não encontrada
     * @throws IllegalStateException    se a origem não possuir saldo suficiente
     */
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void transfer(Long fromId, Long toId, BigDecimal amount) {

        // ── 1. Validação de argumentos ────────────────────────────────────────
        if (fromId == null || toId == null) {
            throw new IllegalArgumentException("IDs de origem e destino não podem ser nulos.");
        }
        if (fromId.equals(toId)) {
            throw new IllegalArgumentException("Origem e destino devem ser benefícios distintos.");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("O valor da transferência deve ser positivo.");
        }

        // ── 2. Busca com Pessimistic Write Lock ───────────────────────────────
        //   Bloqueia as linhas no banco durante toda a transação,
        //   impedindo que outra transação concorrente leia/escreva nelas
        //   antes do commit (evita Lost Update / dirty read).
        //   A ordem de lock segue o menor ID para evitar deadlock entre transações.
        Long firstId  = fromId < toId ? fromId : toId;
        Long secondId = fromId < toId ? toId   : fromId;

        Beneficio first  = em.find(Beneficio.class, firstId,  LockModeType.PESSIMISTIC_WRITE);
        Beneficio second = em.find(Beneficio.class, secondId, LockModeType.PESSIMISTIC_WRITE);

        Beneficio from = fromId.equals(firstId) ? first : second;
        Beneficio to   = toId.equals(firstId)   ? first : second;

        // ── 3. Verificação de existência ──────────────────────────────────────
        if (from == null) {
            throw new IllegalArgumentException("Benefício de origem não encontrado: id=" + fromId);
        }
        if (to == null) {
            throw new IllegalArgumentException("Benefício de destino não encontrado: id=" + toId);
        }

        // ── 4. Verificação de saldo ────────────────────────────────────────────
        if (from.getValor().compareTo(amount) < 0) {
            throw new IllegalStateException(
                String.format("Saldo insuficiente. Disponível: %.2f, Solicitado: %.2f",
                    from.getValor(), amount));
        }

        // ── 5. Efetua a transferência ──────────────────────────────────────────
        from.setValor(from.getValor().subtract(amount));
        to.setValor(to.getValor().add(amount));

        // em.merge() não é necessário para entidades managed, mas é mantido
        // explicitamente para clareza de intenção.
        em.merge(from);
        em.merge(to);

        // O @Version garante que, se outra transação modificou os registros
        // entre o find e o merge, o JPA lançará OptimisticLockException,
        // e o container fará rollback automaticamente.
    }
}
