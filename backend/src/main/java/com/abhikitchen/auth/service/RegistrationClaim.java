package com.abhikitchen.auth.service;

import com.abhikitchen.users.ContactChannel;

/** A contact proven by OTP for someone who has no account yet. */
public record RegistrationClaim(ContactChannel channel, String destination) {
}
