package com.abhikitchen.addresses.service;

import com.abhikitchen.addresses.repository.UserAddressRepository;
import com.abhikitchen.users.service.AccountDeleted;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Saved addresses go with the account. Delivered orders keep their own snapshot. */
@Component
class AddressCleanup {

    private final UserAddressRepository addresses;

    AddressCleanup(UserAddressRepository addresses) {
        this.addresses = addresses;
    }

    @EventListener
    void onAccountDeleted(AccountDeleted event) {
        addresses.deleteAll(addresses.findByUserIdAndDeletedAtIsNull(event.userId()));
    }
}
