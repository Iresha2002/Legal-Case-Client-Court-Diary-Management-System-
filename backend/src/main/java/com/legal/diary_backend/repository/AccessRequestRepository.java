package com.legal.diary_backend.repository;

import com.legal.diary_backend.entity.AccessRequest;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccessRequestRepository extends JpaRepository<AccessRequest, Long> {
    List<AccessRequest> findByRequester_IdOrderByCreatedAtDescIdDesc(Long requesterId);

    List<AccessRequest> findByLegalCase_IdInOrderByCreatedAtDescIdDesc(Collection<Long> caseIds);

    List<AccessRequest> findAllByOrderByCreatedAtDescIdDesc();

    boolean existsByLegalCase_IdAndRequester_IdAndStatus(Long caseId, Long requesterId, String status);
}
