package com.backend.bangbangbwa.domain.property.repository;

import com.backend.bangbangbwa.domain.property.entity.Property;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PropertyRepository extends JpaRepository<Property, Long> {

    Optional<Property> findByIdAndDeletedAtIsNull(Long propertyId);
}
