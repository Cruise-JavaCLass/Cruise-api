package com.cruise.pos.repository;

import com.cruise.pos.entity.PosTransaction;
import com.cruise.pos.enums.PaymentMethod;
import com.cruise.pos.enums.TransactionStatus;
import jakarta.persistence.LockModeType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public interface PosTransactionRepository extends JpaRepository<PosTransaction, Long>, JpaSpecificationExecutor<PosTransaction> {

    Optional<PosTransaction> findByTransactionUuid(String transactionUuid);

    Optional<PosTransaction> findByIdempotencyKey(String idempotencyKey);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM PosTransaction t WHERE t.id = :id")
    Optional<PosTransaction> findByIdWithLock(@Param("id") Long id);

    Page<PosTransaction> findByShiftId(Long shiftId, Pageable pageable);

    List<PosTransaction> findByShiftId(Long shiftId);

    List<PosTransaction> findByCabinNumber(String cabinNumber);

    List<PosTransaction> findByCabinNumberOrderByCreatedAtAsc(String cabinNumber);

    List<PosTransaction> findByOriginalTransactionId(Long originalTransactionId);

    /**
     * Queries paginated transactions using dynamic JPA Criteria predicates to avoid PostgreSQL null-parameter type errors.
     */
    default Page<PosTransaction> findWithFilters(
            String stationId,
            String cashierId,
            TransactionStatus status,
            PaymentMethod paymentMethod,
            String cabinNumber,
            Instant startDate,
            Instant endDate,
            Pageable pageable
    ) {
        return findAll(
                buildFilterSpec(stationId, cashierId, status, paymentMethod, cabinNumber, startDate, endDate),
                pageable
        );
    }

    /**
     * Loads filtered transactions for operational reporting without passing untyped null parameters to PostgreSQL.
     */
    default List<PosTransaction> findTransactionsForReport(
            String stationId,
            TransactionStatus status,
            PaymentMethod paymentMethod,
            Instant startDate,
            Instant endDate
    ) {
        return findAll(buildFilterSpec(stationId, null, status, paymentMethod, null, startDate, endDate));
    }

    private static Specification<PosTransaction> buildFilterSpec(
            String stationId,
            String cashierId,
            TransactionStatus status,
            PaymentMethod paymentMethod,
            String cabinNumber,
            Instant startDate,
            Instant endDate
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (stationId != null) {
                predicates.add(cb.equal(root.get("stationId"), stationId));
            }
            if (cashierId != null) {
                predicates.add(cb.equal(root.get("cashierId"), cashierId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (paymentMethod != null) {
                predicates.add(cb.equal(root.get("paymentMethod"), paymentMethod));
            }
            if (cabinNumber != null) {
                predicates.add(cb.equal(root.get("cabinNumber"), cabinNumber));
            }
            if (startDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), startDate));
            }
            if (endDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), endDate));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
