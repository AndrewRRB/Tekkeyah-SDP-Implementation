package com.tekkeyah.repository;

import com.tekkeyah.model.entity.TaxDocument;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaxDocumentRepository extends JpaRepository<TaxDocument, Integer> {
}
