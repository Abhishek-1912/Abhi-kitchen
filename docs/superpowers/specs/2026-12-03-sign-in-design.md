# Step 5, first part: sign-in and user accounts

3 December 2026 · **Approved and built** (backend) on 3 December 2026.

## Intent

Customers choose **mobile OTP or email OTP**. Email is sent through Resend. This extends PRD 5.1, which has mobile OTP only.

## Approaches

| | Approach | Trade-off | Result |
|---|---|---|---|
| A | Mobile OTP only; email just for testing | Matches the PRD; useless to real users until SMS works | Not chosen |
| B | Email OTP only | No SMS cost; phone numbers never verified | Not chosen |
| **C** | Customer chooses | More to build; still needs an SMS provider | **Chosen by the owner** |

## Who signs in how

| Who | Method |
|---|---|
| Customer | Mobile OTP or email OTP |
| Delivery partner | Mobile OTP only (my proposal: kitchen and customers must reach them by phone) |
| Admin and kitchen staff | Email and password (approved earlier, D9) |

## Account rules (my proposals)

- Every customer gives a name and mobile number, because delivery needs a number to call.
- Someone who signs up by email has an **unverified** number until they confirm it by SMS. An unverified number
  never signs anyone in or opens another account.
- A customer can add the other method in their profile, and must confirm it by OTP before it works for sign-in.
- Accounts are never merged automatically on an unverified phone or email.
- Requesting a code gives the same reply whether or not an account exists.

## Code and session rules (my proposals)

- 6-digit code, valid 5 minutes, 5 attempts, resend after 30 seconds, at most 3 codes in 10 minutes per
  destination, plus a limit per IP address. Your design screen shows 4 digits; I recommend 6.
- Codes are stored only as keyed hashes. Expiry and limits are configurable.
- Access token 15 minutes. Refresh token 30 days, replaced on each use; reuse of an old one signs out every session.
- Admin passwords are hashed with BCrypt. The first admin is created from values in your local settings.

## Sending codes

- One `OtpSender` interface in `integrations`, with one implementation per channel.
- Email: Resend, using `RESEND_API_KEY` and `EMAIL_FROM` from settings. Never stored in code.
- SMS: until a provider is chosen, a local-only sender writes the code to the developer's log. Outside local
  development, mobile OTP stays switched off until a real provider is configured.
- Emailing real customers needs a domain you own, verified in Resend.

## Changes

- **Database (V8):** `users` gains `phone_verified_at` and `email_verified_at`; phone and customer email are unique
  only once verified. `otp_verifications.phone` becomes `destination`, with a `channel` column.
- **API:** `send-otp` and `verify-otp` take a channel and destination. Two new endpoints send and confirm a code
  for adding a phone or email to a profile.

## Included

Auth endpoints 1 to 7, customer profile 8 to 10, role and permission checks, rate limiting, audit entries, tests.
App screens come in Step 6.

## Done when

Tests cover sign-up and sign-in on both channels, wrong, expired and reused codes, rate limits, unverified
numbers, token rotation and logout, admin login, and each role being refused where it should be.

## Left to the builder

Class layout, message wording and the email template.

## As built

- `logout` needs only the refresh token, so a session can be ended after the access token expires.
- Profile update also accepts the phone number. A changed contact becomes unverified, and the change is refused
  if no verified contact would remain.
- Delivery partner approval is checked when the delivery module is built.
- Deleting an account removes its name, contacts, saved addresses and sessions.
