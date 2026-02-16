package com.contextqa.repository;

import com.contextqa.entity.EntityModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface EntityModelRepository extends JpaRepository<EntityModel, UUID> {

    Optional<EntityModel> findByName(String name);

    List<EntityModel> findByEntityType(String entityType);
}