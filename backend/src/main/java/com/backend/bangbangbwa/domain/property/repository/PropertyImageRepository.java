package com.backend.bangbangbwa.domain.property.repository;

import com.backend.bangbangbwa.domain.property.entity.PropertyImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PropertyImageRepository extends JpaRepository<PropertyImage, Long> {

    List<PropertyImage> findByPropertyIdOrderBySequenceAsc(Long propertyId);

    Optional<PropertyImage> findByIdAndPropertyId(Long id, Long propertyId);

    int countByPropertyId(Long propertyId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE PropertyImage pi
            SET pi.sequence = pi.sequence - 1
            WHERE pi.property.id = :propertyId
              AND pi.sequence > :sequence
            """)
    void shiftSequenceAfterDeletion(
            @Param("propertyId") Long propertyId,
            @Param("sequence") int sequence
    );
}
