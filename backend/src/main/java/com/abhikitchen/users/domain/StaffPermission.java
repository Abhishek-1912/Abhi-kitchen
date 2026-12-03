package com.abhikitchen.users.domain;

import com.abhikitchen.common.persistence.TimestampedEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "staff_permissions")
public class StaffPermission extends TimestampedEntity {

    @Id
    private UUID userId;

    private boolean canAcceptReject;

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public boolean isCanAcceptReject() {
        return canAcceptReject;
    }

    public void setCanAcceptReject(boolean canAcceptReject) {
        this.canAcceptReject = canAcceptReject;
    }
}
