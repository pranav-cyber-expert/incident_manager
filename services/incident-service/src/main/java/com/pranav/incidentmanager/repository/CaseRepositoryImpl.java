package com.pranav.incidentmanager.repository;

import com.pranav.incidentmanager.dto.CaseSearchCriteriaDTO;
import com.pranav.incidentmanager.entity.Case;
import com.pranav.incidentmanager.entity.CaseSeverity;
import com.pranav.incidentmanager.entity.CaseStatus;
import com.pranav.incidentmanager.entity.SlaStatus;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

@Repository
public class CaseRepositoryImpl implements CaseRepositoryCustom {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Page<Case> search(CaseSearchCriteriaDTO criteria, Pageable pageable) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();

        CriteriaQuery<Case> query = cb.createQuery(Case.class);
        Root<Case> root = query.from(Case.class);
        List<Predicate> predicates = buildPredicates(criteria, cb, root);
        query.where(predicates.toArray(new Predicate[0]));
        query.orderBy(cb.desc(root.get("id")));

        TypedQuery<Case> typedQuery = entityManager.createQuery(query);
        typedQuery.setFirstResult((int) pageable.getOffset());
        typedQuery.setMaxResults(pageable.getPageSize());
        List<Case> content = typedQuery.getResultList();

        CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
        Root<Case> countRoot = countQuery.from(Case.class);
        List<Predicate> countPredicates = buildPredicates(criteria, cb, countRoot);
        countQuery.select(cb.count(countRoot)).where(countPredicates.toArray(new Predicate[0]));
        Long total = entityManager.createQuery(countQuery).getSingleResult();

        return new PageImpl<>(content, pageable, total);
    }

    private List<Predicate> buildPredicates(CaseSearchCriteriaDTO criteria, CriteriaBuilder cb, Root<Case> root) {
        List<Predicate> predicates = new ArrayList<>();

        if (!Boolean.TRUE.equals(criteria.getIncludeArchived())) {
            predicates.add(cb.isNull(root.get("deletedAt")));
        }
        if (criteria.getStatus() != null && !criteria.getStatus().isBlank()) {
            predicates.add(cb.equal(root.get("status"), CaseStatus.valueOf(criteria.getStatus())));
        }
        if (criteria.getSeverity() != null && !criteria.getSeverity().isBlank()) {
            predicates.add(cb.equal(root.get("severity"), CaseSeverity.valueOf(criteria.getSeverity())));
        }
        if (criteria.getSlaStatus() != null && !criteria.getSlaStatus().isBlank()) {
            predicates.add(cb.equal(root.get("slaStatus"), SlaStatus.valueOf(criteria.getSlaStatus())));
        }
        if (criteria.getTeamId() != null) {
            predicates.add(cb.equal(root.get("assignmentGroupId"), criteria.getTeamId()));
        }
        if (criteria.getAssigneeId() != null) {
            predicates.add(cb.equal(root.get("assigneeId"), criteria.getAssigneeId()));
        }
        if (criteria.getMajorIncident() != null) {
            predicates.add(cb.equal(root.get("majorIncident"), criteria.getMajorIncident()));
        }
        if (criteria.getKeyword() != null && !criteria.getKeyword().isBlank()) {
            String pattern = "%" + criteria.getKeyword().toLowerCase() + "%";
            predicates.add(cb.or(
                    cb.like(cb.lower(root.get("title")), pattern),
                    cb.like(cb.lower(root.get("description")), pattern)
            ));
        }

        return predicates;
    }
}
