# Abhi Kitchen

Single cloud kitchen food ordering and delivery platform.

| Folder | What it is |
|---|---|
| `backend/` | Spring Boot 4.1.2 API, Java 17, Flyway migrations |
| `apps/customer/`, `apps/delivery/` | Expo SDK 58 apps (development builds) |
| `admin/` | React + Vite admin dashboard |
| `packages/` | Shared API client, auth, realtime and native UI code |
| `infra/` | Local PostgreSQL and the backend Dockerfile |

Current state: project setup and database (see [docs/database.md](docs/database.md)). Sign-in, profile, kitchen settings, addresses, menu, cart, coupon, order, cash-on-delivery, own-delivery and live tracking APIs are built.
Online payment (Razorpay) and third-party delivery are switched off. Each app shows whether it can reach the backend.

## You need

JDK 17 or newer, Docker Desktop (running), Node 24, and pnpm (`corepack enable`, or prefix commands with `npx pnpm@12.25.1`).
Mobile builds also need Xcode (iOS) and Android Studio (Android).

## First run

Run each from the repository root.

```bash
cp -n .env.example .env
```

Generate three keys, one each for `DELIVERY_OTP_KEY`, `JWT_SECRET` and `OTP_HASH_KEY` in `.env`:

```bash
openssl rand -base64 32
```

```bash
docker compose --env-file .env -f infra/docker-compose.yml up -d --wait
```

```bash
set -a; . ./.env; set +a; (cd backend && ./mvnw spring-boot:run)
```

In a second terminal:

```bash
pnpm install
```

```bash
pnpm --filter @abhikitchen/admin dev
```

- Admin: http://localhost:5180
- API health: http://localhost:8095/actuator/health
- API docs (local only): http://localhost:8095/swagger-ui.html

## Sign-in settings

- With `OTP_LOG_CODES=true`, codes appear in the backend log. This is for your own machine only.
- For real email, put your Resend key in `RESEND_API_KEY`. The `onboarding@resend.dev` sender is for testing;
  verify your own domain in Resend before emailing customers.
- Mobile codes need an SMS provider, which is not chosen yet.
- For the first admin, fill `ADMIN_NAME`, `ADMIN_PHONE`, `ADMIN_EMAIL` and `ADMIN_PASSWORD`, then restart.

## Kitchen setup

The kitchen shows as closed and refuses addresses until the admin saves settings with `PUT /api/v1/admin/settings`
(hours, kitchen location, radius, charges, tax rate).

## Menu pictures

Pictures are saved on the server in `backend/data/uploads` and served under `/uploads`; no outside account is
needed. Upload one as multipart field `file` to `POST /api/v1/admin/uploads/images` (JPEG, PNG or WebP, up to
5 MB). On a phone, set `PUBLIC_BASE_URL` to your computer's network address before uploading.
In production the folder (`/data/uploads` in the Docker image) needs a disk that survives restarts, plus backups.

## Orders and payments

- Only cash on delivery works. `POST /api/v1/orders` needs an `Idempotency-Key` header.
- UPI, card and the Razorpay addresses (`/api/v1/payments/create-order`, `/verify`, `/webhooks/{provider}`,
  refunds) answer `ONLINE_PAYMENT_UNAVAILABLE`.
- Cash is recorded by the delivery partner at the door and reconciled by the admin.
- If cooked food cannot be delivered, the admin ends the order with
  `POST /api/v1/admin/orders/{id}/delivery-failed` and a reason the customer will see. This cancels the order and
  frees the partner. Cash already recorded as collected stays recorded; return it to the customer yourself.
- Tax is charged on food after any discount; the delivery fee is not taxed. Confirm both with your accountant.

## Delivery and tracking

1. The admin creates a partner (`POST /api/v1/admin/partners`) and approves them.
2. The partner signs in by OTP, goes online, and the admin assigns an order that is ready for pickup.
3. The partner accepts, picks up, starts the trip, records the cash and enters the customer's 4-digit code.
   Five wrong codes lock it for five minutes.

Location is accepted only during a delivery and deleted afterwards (hourly job). Live updates use STOMP at
`/ws`: send `Authorization: Bearer <token>` in the CONNECT frame, then subscribe to
`/topic/orders/{orderId}/tracking` or, for admin and kitchen staff, `/topic/kitchen/orders`. The broker is
in memory, so this assumes a single backend server. There is no arrival estimate yet.

## Notifications, reviews and reports

- Each order step is saved to the customer's notification list, and a new delivery to the partner's. Phone push
  is not sent yet: device tokens are stored for when a push service is set up. No promotional messages are sent.
- An order not accepted within 10 minutes (`ALERT_UNACCEPTED_AFTER`) alerts the admin and the staff who may
  accept orders, once. It is never rejected automatically.
- A customer may review a delivered order once. "Popular" is portions delivered in the last 30 days.
- Banners are managed at `/api/v1/admin/banners`, kitchen staff at `/api/v1/admin/staff`.
- Reports are under `/api/v1/admin/reports`. Days are Indian time and default to the last 30. Sales are the
  totals of delivered orders by the day placed; money received is in the payments report.

## Mobile apps

The first command builds and installs the development build.

```bash
pnpm --filter @abhikitchen/customer ios
```

```bash
pnpm --filter @abhikitchen/delivery android
```

On a real phone, copy the app's `.env.example` to `.env` and set `EXPO_PUBLIC_API_URL`.

## Checks

```bash
(cd backend && ./mvnw verify)
```

```bash
pnpm typecheck && pnpm test && pnpm build:admin
```

## Not set up yet

- Phone push notifications (needs a Firebase project).
- Staging and production deployment, including where menu pictures are kept in production.
- App identifiers `com.abhikitchen.customer` and `com.abhikitchen.delivery` are provisional; confirm before store registration.
