package com.abhikitchen.orders.settings.service;

import com.abhikitchen.common.audit.service.AuditService;
import com.abhikitchen.common.contact.Contacts;
import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.common.web.Money;
import com.abhikitchen.orders.settings.domain.KitchenSettings;
import com.abhikitchen.orders.settings.repository.KitchenSettingsRepository;
import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class KitchenSettingsServiceImpl implements KitchenSettingsService {

    private static final ZoneId KITCHEN_ZONE = ZoneId.of("Asia/Kolkata");

    private final KitchenSettingsRepository repository;
    private final AuditService audit;

    KitchenSettingsServiceImpl(KitchenSettingsRepository repository, AuditService audit) {
        this.repository = repository;
        this.audit = audit;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SettingsValues> current() {
        return row().map(KitchenSettingsServiceImpl::values);
    }

    @Override
    public SettingsValues save(UUID adminId, SettingsValues v) {
        if (v.openingTime().equals(v.closingTime())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_HOURS", "Opening and closing time must differ");
        }
        KitchenSettings s = row().orElseGet(KitchenSettings::new);
        s.setOpeningTime(v.openingTime());
        s.setClosingTime(v.closingTime());
        s.setTemporarilyClosed(v.temporarilyClosed());
        s.setKitchenLatitude(v.kitchenLatitude());
        s.setKitchenLongitude(v.kitchenLongitude());
        s.setServiceRadiusKm(v.serviceRadiusKm());
        s.setMinOrderValue(v.minOrderValue());
        s.setAvgPrepTimeMin(v.avgPrepTimeMin());
        s.setDeliveryCharge(v.deliveryCharge());
        s.setFreeDeliveryThreshold(v.freeDeliveryThreshold());
        s.setTaxRate(v.taxRate());
        s.setSupportPhone(blank(v.supportPhone()) ? null : v.supportPhone().trim());
        s.setSupportEmail(blank(v.supportEmail()) ? null : Contacts.email(v.supportEmail()));
        KitchenSettings saved = repository.saveAndFlush(s);
        audit.record(adminId, "SAVE_SETTINGS", "KitchenSettings", saved.getId());
        return values(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PublicSettings publicView() {
        return row().map(s -> new PublicSettings(true,
                !s.isTemporarilyClosed()
                        && OpeningHours.covers(s.getOpeningTime(), s.getClosingTime(), LocalTime.now(KITCHEN_ZONE)),
                s.isTemporarilyClosed(), s.getOpeningTime(), s.getClosingTime(), Money.format(s.getMinOrderValue()),
                Money.format(s.getDeliveryCharge()), Money.format(s.getFreeDeliveryThreshold()),
                s.getAvgPrepTimeMin(), s.getSupportPhone(), s.getSupportEmail()))
                .orElseGet(() -> new PublicSettings(false, false, false, null, null, null, null, null, null, null, null));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean delivers(BigDecimal latitude, BigDecimal longitude) {
        KitchenSettings s = row().orElseThrow(() -> new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                "SERVICE_AREA_NOT_CONFIGURED", "Delivery is not set up yet"));
        return OpeningHours.distanceKm(s.getKitchenLatitude().doubleValue(), s.getKitchenLongitude().doubleValue(),
                latitude.doubleValue(), longitude.doubleValue()) <= s.getServiceRadiusKm().doubleValue();
    }

    private Optional<KitchenSettings> row() {
        return repository.findAll().stream().findFirst();
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private static SettingsValues values(KitchenSettings s) {
        return new SettingsValues(s.getOpeningTime(), s.getClosingTime(), s.isTemporarilyClosed(),
                s.getKitchenLatitude(), s.getKitchenLongitude(), s.getServiceRadiusKm(), s.getMinOrderValue(),
                s.getAvgPrepTimeMin(), s.getDeliveryCharge(), s.getFreeDeliveryThreshold(), s.getTaxRate(),
                s.getSupportPhone(), s.getSupportEmail());
    }
}
