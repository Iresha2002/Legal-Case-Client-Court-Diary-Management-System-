package com.legal.diary_backend.repository;

import com.legal.diary_backend.entity.DocumentType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentTypeRepository extends JpaRepository<DocumentType, Long> {
    Optional<DocumentType> findByNameIgnoreCase(String name);
}
