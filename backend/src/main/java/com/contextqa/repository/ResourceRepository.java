package com.contextqa.repository;

import com.contextqa.entity.Resource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ResourceRepository extends JpaRepository<Resource, UUID> {

    List<Resource> findByKind(String kind);

    List<Resource> findByStatus(String status);

    List<Resource> findByKindAndStatusOrderByPriorityAsc(String kind, String status);
}