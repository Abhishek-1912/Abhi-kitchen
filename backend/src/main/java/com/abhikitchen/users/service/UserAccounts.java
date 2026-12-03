package com.abhikitchen.users.service;

import com.abhikitchen.users.ContactChannel;
import java.util.Optional;
import java.util.UUID;

/** The only way other modules read or change accounts. Contacts passed in must already be normalised. */
public interface UserAccounts {

    Optional<UserAccount> findById(UUID id);

    /** The account that owns this verified contact, or an admin-created partner awaiting first verification. */
    Optional<UserAccount> findForOtpSignIn(ContactChannel channel, String destination);

    /** Marks the contact verified if it was not yet (a partner's first sign-in). */
    UserAccount markVerified(UUID id, ContactChannel channel);

    /** {@code verified} names the contact proven by OTP; the other one is stored unverified. */
    UserAccount createCustomer(String name, String phone, String email, ContactChannel verified);

    /** Staff and admins only. Returns empty unless the password matches an active account. */
    Optional<UserAccount> authenticateStaff(String email, String password);

    /** Creates the first admin if none exists. */
    boolean createFirstAdmin(String name, String phone, String email, String password);

    /** Created by an admin. The partner proves the mobile number or email at first sign-in. */
    UserAccount createDeliveryPartner(String name, String phone, String email);

    UserAccount updateProfile(UUID id, String name, String phone, String email);

    UserAccount setVerifiedContact(UUID id, ContactChannel channel, String destination);

    void delete(UUID id);
}
