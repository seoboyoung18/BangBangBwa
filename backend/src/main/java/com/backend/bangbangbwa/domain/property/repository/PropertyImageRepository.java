package com.backend.bangbangbwa.domain.property.repository;

import com.backend.bangbangbwa.domain.property.entity.PropertyImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PropertyImageRepository extends JpaRepository<PropertyImage, Long> {

    List<PropertyImage> findByPropertyIdOrderBySequenceAsc(Long propertyId);

    Optional<PropertyImage> findByIdAndPropertyId(Long id, Long propertyId);

    int countByPropertyId(Long propertyId);
}
