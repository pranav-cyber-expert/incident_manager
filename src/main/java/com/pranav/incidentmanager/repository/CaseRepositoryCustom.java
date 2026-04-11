package com.pranav.incidentmanager.repository;

import com.pranav.incidentmanager.dto.CaseSearchCriteriaDTO;
import com.pranav.incidentmanager.entity.Case;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CaseRepositoryCustom {
    Page<Case> search(CaseSearchCriteriaDTO criteria, Pageable pageable);
}
