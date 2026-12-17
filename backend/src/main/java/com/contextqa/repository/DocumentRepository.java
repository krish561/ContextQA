package com.contextqa.repository;

import com.contextqa.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

@Repository
public interface DocumentRepository extends JpaRepository<Document, UUID> {
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Document d where d.id = ?1")
    int removeDocument(UUID id);
}