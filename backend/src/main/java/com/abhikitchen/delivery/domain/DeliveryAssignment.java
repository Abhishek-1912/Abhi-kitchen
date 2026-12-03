package com.abhikitchen.delivery.domain;

import com.abhikitchen.common.persistence.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "delivery_assignments")
public class DeliveryAssignment extends BaseEntity {

    private UUID orderId;

    private UUID partnerId;

    private UUID providerId;

    @Enumerated(EnumType.STRING)
    private AssignmentStatus status;

    private String externalReference;

    private String trackingUrl;

    private BigDecimal quotedFee;

    private BigDecimal partnerEarning;

    private String rejectReason;

    private Instant acceptedAt;

    private Instant pickedUpAt;

    private Instant deliveredAt;

    private int otpAttempts;

    private Instant otpLockedUntil;

    public UUID getOrderId() {
        return orderId;
    }

    public void setOrderId(UUID orderId) {
        this.orderId = orderId;
    }

    public UUID getPartnerId() {
        return partnerId;
    }

    public void setPartnerId(UUID partnerId) {
        this.partnerId = partnerId;
    }

    public UUID getProviderId() {
        return providerId;
    }

    public void setProviderId(UUID providerId) {
        this.providerId = providerId;
    }

    public AssignmentStatus getStatus() {
        return status;
    }

    public void setStatus(AssignmentStatus status) {
        this.status = status;
    }

    public String getExternalReference() {
        return externalReference;
    }

    public void setExternalReference(String externalReference) {
        this.externalReference = externalReference;
    }

    public String getTrackingUrl() {
        return trackingUrl;
    }

    public void setTrackingUrl(String trackingUrl) {
        this.trackingUrl = trackingUrl;
    }

    public BigDecimal getQuotedFee() {
        return quotedFee;
    }

    public void setQuotedFee(BigDecimal quotedFee) {
        this.quotedFee = quotedFee;
    }

    public BigDecimal getPartnerEarning() {
        return partnerEarning;
    }

    public void setPartnerEarning(BigDecimal partnerEarning) {
        this.partnerEarning = partnerEarning;
    }

    public String getRejectReason() {
        return rejectReason;
    }

    public void setRejectReason(String rejectReason) {
        this.rejectReason = rejectReason;
    }

    public Instant getAcceptedAt() {
        return acceptedAt;
    }

    public void setAcceptedAt(Instant acceptedAt) {
        this.acceptedAt = acceptedAt;
    }

    public Instant getPickedUpAt() {
        return pickedUpAt;
    }

    public void setPickedUpAt(Instant pickedUpAt) {
        this.pickedUpAt = pickedUpAt;
    }

    public Instant getDeliveredAt() {
        return deliveredAt;
    }

    public void setDeliveredAt(Instant deliveredAt) {
        this.deliveredAt = deliveredAt;
    }

    public int getOtpAttempts() {
        return otpAttempts;
    }

    public void setOtpAttempts(int otpAttempts) {
        this.otpAttempts = otpAttempts;
    }

    public Instant getOtpLockedUntil() {
        return otpLockedUntil;
    }

    public void setOtpLockedUntil(Instant otpLockedUntil) {
        this.otpLockedUntil = otpLockedUntil;
    }
}
