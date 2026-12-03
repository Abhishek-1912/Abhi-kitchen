package com.abhikitchen.tracking.repository;

import com.abhikitchen.tracking.domain.DeliveryLocation;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface DeliveryLocationRepository extends JpaRepository<DeliveryLocation, UUID> {

    Optional<DeliveryLocation> findFirstByAssignmentIdOrderByRecordedAtDesc(UUID assignmentId);

    @Query("select distinct l.assignmentId from DeliveryLocation l")
    List<UUID> assignmentsWithLocations();

    @Modifying
    @Query("delete from DeliveryLocation l where l.assignmentId in ?1")
    int deleteForAssignments(Collection<UUID> assignmentIds);
}
