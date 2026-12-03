# Database

PostgreSQL 17, 35 tables, managed by Flyway (`backend/src/main/resources/db/migration`).
Never edit a migration that has run on a shared environment; add a new one.

| Migration | Tables |
|---|---|
| V1 | outbox_events |
| V2 | users, user_addresses, otp_verifications, refresh_tokens, staff_permissions |
| V3 | food_categories, food_items, food_addon_groups, food_addons, food_item_addons, carts, cart_items, cart_item_addons |
| V4 | coupons, orders, order_items, order_item_addons, order_addresses, order_status_history, coupon_usages, reviews, banners |
| V5 | payments, refunds, payment_webhooks |
| V6 | delivery_partners, delivery_providers, delivery_assignments, delivery_locations, delivery_events |
| V7 | notifications, notification_tokens, kitchen_settings, audit_logs |
| V8 | email sign-in: verified phone and email on users, OTP destination and channel, token rotation |
| V9 | kitchen location on kitchen_settings, used for the delivery radius |
| V10 | order_number_seq, for order numbers AK-1001 onwards |
| V11 | wrong delivery-code attempts and lock time on delivery_assignments |
| V12 | the order a notification is about; one unaccepted-order alert per person and order |

## Conventions

- UUID keys, `NUMERIC(10,2)` rupees, UTC `TIMESTAMPTZ`, `created_at` and `updated_at` everywhere.
- Entities link to other modules by id only. The database enforces the foreign keys.
- `kitchen_settings` allows one row and is not pre-filled.

## Differences from the approved ER diagram

- `orders.delivery_otp_encrypted` replaces `delivery_otp_hash`: the customer app must display the OTP.
- The order idempotency key is unique per customer, not globally.
- Phone numbers and staff emails are unique among accounts that are not deleted.
- `food_categories` has `deleted_at`, for the approved soft delete.
- `kitchen_settings` has a `singleton` column that keeps it to one row.
- `payments.cod_status` values: PENDING, COLLECTED, RECONCILED.
- `refunds.status` values: PENDING, COMPLETED, FAILED.
- Assignment status values: REQUESTED, ACCEPTED, PICKED_UP, OUT_FOR_DELIVERY, DELIVERED, REJECTED, CANCELLED, FAILED.
