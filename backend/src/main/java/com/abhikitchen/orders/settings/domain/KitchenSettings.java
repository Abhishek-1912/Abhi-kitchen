package com.abhikitchen.orders.settings.domain;

import com.abhikitchen.common.persistence.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalTime;

@Entity
@Table(name = "kitchen_settings")
public class KitchenSettings extends BaseEntity {

    private boolean singleton = true;

    private LocalTime openingTime;

    private LocalTime closingTime;

    private boolean temporarilyClosed;

    private BigDecimal serviceRadiusKm;

    private BigDecimal minOrderValue;

    private int avgPrepTimeMin;

    private BigDecimal deliveryCharge;

    private BigDecimal freeDeliveryThreshold;

    private BigDecimal taxRate;

    private String supportPhone;

    private String supportEmail;

    private BigDecimal kitchenLatitude;

    private BigDecimal kitchenLongitude;

    public LocalTime getOpeningTime() {
        return openingTime;
    }

    public void setOpeningTime(LocalTime openingTime) {
        this.openingTime = openingTime;
    }

    public LocalTime getClosingTime() {
        return closingTime;
    }

    public void setClosingTime(LocalTime closingTime) {
        this.closingTime = closingTime;
    }

    public boolean isTemporarilyClosed() {
        return temporarilyClosed;
    }

    public void setTemporarilyClosed(boolean temporarilyClosed) {
        this.temporarilyClosed = temporarilyClosed;
    }

    public BigDecimal getServiceRadiusKm() {
        return serviceRadiusKm;
    }

    public void setServiceRadiusKm(BigDecimal serviceRadiusKm) {
        this.serviceRadiusKm = serviceRadiusKm;
    }

    public BigDecimal getMinOrderValue() {
        return minOrderValue;
    }

    public void setMinOrderValue(BigDecimal minOrderValue) {
        this.minOrderValue = minOrderValue;
    }

    public int getAvgPrepTimeMin() {
        return avgPrepTimeMin;
    }

    public void setAvgPrepTimeMin(int avgPrepTimeMin) {
        this.avgPrepTimeMin = avgPrepTimeMin;
    }

    public BigDecimal getDeliveryCharge() {
        return deliveryCharge;
    }

    public void setDeliveryCharge(BigDecimal deliveryCharge) {
        this.deliveryCharge = deliveryCharge;
    }

    public BigDecimal getFreeDeliveryThreshold() {
        return freeDeliveryThreshold;
    }

    public void setFreeDeliveryThreshold(BigDecimal freeDeliveryThreshold) {
        this.freeDeliveryThreshold = freeDeliveryThreshold;
    }

    public BigDecimal getTaxRate() {
        return taxRate;
    }

    public void setTaxRate(BigDecimal taxRate) {
        this.taxRate = taxRate;
    }

    public String getSupportPhone() {
        return supportPhone;
    }

    public void setSupportPhone(String supportPhone) {
        this.supportPhone = supportPhone;
    }

    public String getSupportEmail() {
        return supportEmail;
    }

    public void setSupportEmail(String supportEmail) {
        this.supportEmail = supportEmail;
    }

    public BigDecimal getKitchenLatitude() {
        return kitchenLatitude;
    }

    public void setKitchenLatitude(BigDecimal kitchenLatitude) {
        this.kitchenLatitude = kitchenLatitude;
    }

    public BigDecimal getKitchenLongitude() {
        return kitchenLongitude;
    }

    public void setKitchenLongitude(BigDecimal kitchenLongitude) {
        this.kitchenLongitude = kitchenLongitude;
    }
}
