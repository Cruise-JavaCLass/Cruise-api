package com.cruise.pos.repository;

import com.cruise.pos.entity.SystemAuditLog;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Repository
public interface SystemAuditLogRepository extends JpaRepository<SystemAuditLog, Long>, JpaSpecificationExecutor<SystemAuditLog> {

    /**
     * Searches audit logs using dynamic JPA Criteria predicates to avoid PostgreSQL null-parameter type errors.
     */
    default Page<SystemAuditLog> searchAuditLogs(
            String category,
            String action,
            String actor,
            String targetId,
            Instant fromDate,
            Instant toDate,
            Pageable pageable
    ) {
        Pageable effectivePageable = (pageable != null && pageable.isPaged() && pageable.getSort().isUnsorted())
                ? PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(Sort.Direction.DESC, "createdAt"))
                : pageable;
        return findAll(buildFilterSpec(category, action, actor, targetId, fromDate, toDate), effectivePageable);
    }

    /**
     * Exports filtered audit logs ordered newest-first up to the requested page bound.
     */
    default List<SystemAuditLog> exportAuditLogs(
            String category,
            String action,
            String actor,
            String targetId,
            Pageable pageable
    ) {
        Pageable effectivePageable = (pageable != null && pageable.isPaged() && pageable.getSort().isUnsorted())
                ? PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(Sort.Direction.DESC, "createdAt"))
                : pageable;
        return findAll(buildFilterSpec(category, action, actor, targetId, null, null), effectivePageable).getContent();
    }

    private static Specification<SystemAuditLog> buildFilterSpec(
            String category,
            String action,
            String actor,
            String targetId,
            Instant fromDate,
            Instant toDate
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (category != null) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (action != null) {
                predicates.add(cb.equal(root.get("action"), action));
            }
            if (actor != null) {
                predicates.add(cb.like(cb.lower(root.get("actor")), "%" + actor.toLowerCase(Locale.ROOT) + "%"));
            }
            if (targetId != null) {
                predicates.add(cb.equal(root.get("targetId"), targetId));
            }
            if (fromDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), fromDate));
            }
            if (toDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), toDate));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
