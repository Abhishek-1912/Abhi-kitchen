package com.abhikitchen.users.repository;

import com.abhikitchen.users.domain.StaffPermission;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StaffPermissionRepository extends JpaRepository<StaffPermission, UUID> {}
