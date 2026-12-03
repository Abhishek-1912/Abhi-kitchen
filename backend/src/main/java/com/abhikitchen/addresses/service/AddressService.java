package com.abhikitchen.addresses.service;

import com.abhikitchen.addresses.domain.UserAddress;
import com.abhikitchen.addresses.repository.UserAddressRepository;
import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.orders.settings.service.KitchenSettingsService;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AddressService {

    private static final int MAX_ADDRESSES = 20;

    private final UserAddressRepository repository;
    private final KitchenSettingsService kitchen;

    AddressService(UserAddressRepository repository, KitchenSettingsService kitchen) {
        this.repository = repository;
        this.kitchen = kitchen;
    }

    @Transactional(readOnly = true)
    public List<AddressView> list(UUID userId) {
        return repository.findByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(userId).stream()
                .sorted(Comparator.comparing(UserAddress::isDefault).reversed())
                .map(this::view)
                .toList();
    }

    @Transactional(readOnly = true)
    public AddressView get(UUID userId, UUID id) {
        return view(require(userId, id));
    }

    public AddressView add(UUID userId, AddressInput input) {
        requireDeliverable(input);
        repository.lockCustomer(userId);
        List<UserAddress> existing = repository.findByUserIdAndDeletedAtIsNull(userId);
        if (existing.size() >= MAX_ADDRESSES) {
            throw new ApiException(HttpStatus.CONFLICT, "TOO_MANY_ADDRESSES", "Delete an address before adding one");
        }
        boolean makeDefault = input.wantsDefault() || existing.isEmpty();
        if (makeDefault) {
            repository.clearDefault(userId);
        }
        UserAddress address = new UserAddress();
        address.setUserId(userId);
        apply(address, input);
        address.setDefault(makeDefault);
        return view(repository.saveAndFlush(address));
    }

    public AddressView update(UUID userId, UUID id, AddressInput input) {
        requireDeliverable(input);
        repository.lockCustomer(userId);
        if (input.wantsDefault()) {
            require(userId, id);
            repository.clearDefault(userId);
        }
        UserAddress address = require(userId, id);
        apply(address, input);
        if (input.wantsDefault()) {
            address.setDefault(true);
        }
        return view(repository.saveAndFlush(address));
    }

    public AddressView makeDefault(UUID userId, UUID id) {
        repository.lockCustomer(userId);
        require(userId, id);
        repository.clearDefault(userId);
        UserAddress address = require(userId, id);
        address.setDefault(true);
        return view(repository.saveAndFlush(address));
    }

    public void delete(UUID userId, UUID id) {
        repository.lockCustomer(userId);
        UserAddress address = require(userId, id);
        boolean wasDefault = address.isDefault();
        address.setDefault(false);
        address.setDeletedAt(Instant.now());
        repository.saveAndFlush(address);
        if (wasDefault) {
            repository.findByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(userId).stream().findFirst()
                    .ifPresent(next -> next.setDefault(true));
        }
    }

    private void requireDeliverable(AddressInput input) {
        if (!kitchen.delivers(input.latitude(), input.longitude())) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "OUTSIDE_SERVICE_AREA",
                    "Sorry, we do not deliver to this location yet");
        }
    }

    private UserAddress require(UUID userId, UUID id) {
        return repository.findByIdAndUserIdAndDeletedAtIsNull(id, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ADDRESS_NOT_FOUND", "Address not found"));
    }

    private static void apply(UserAddress a, AddressInput in) {
        a.setLabel(trimmed(in.label()));
        a.setHouseNo(in.houseNo().trim());
        a.setStreet(in.street().trim());
        a.setLandmark(trimmed(in.landmark()));
        a.setCity(in.city().trim());
        a.setState(in.state().trim());
        a.setPincode(in.pincode());
        a.setLatitude(in.latitude());
        a.setLongitude(in.longitude());
        String line = Stream.of(a.getHouseNo(), a.getStreet(), a.getLandmark())
                .filter(Objects::nonNull)
                .collect(Collectors.joining(", "));
        a.setAddress(line.length() > 500 ? line.substring(0, 500) : line);
    }

    private static String trimmed(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private AddressView view(UserAddress a) {
        return new AddressView(a.getId(), a.getLabel(), a.getHouseNo(), a.getStreet(), a.getLandmark(), a.getAddress(),
                a.getCity(), a.getState(), a.getPincode(), a.getLatitude(), a.getLongitude(), a.isDefault(),
                kitchen.delivers(a.getLatitude(), a.getLongitude()));
    }
}
