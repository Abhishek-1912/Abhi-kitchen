# Abhi Kitchen

Single cloud kitchen food ordering and delivery platform.

| Folder | What it is |
|---|---|
| `backend/` | Spring Boot 4.1.2 API, Java 17, Flyway migrations |
| `apps/customer/`, `apps/delivery/` | Expo SDK 58 apps (development builds). The delivery app is Android only |
| `admin/` | React + Vite admin dashboard |
| `packages/` | Shared API client, auth, realtime and native UI code |
| `infra/` | Local PostgreSQL and the backend Dockerfile |

Current state: project setup and database (see [docs/database.md](docs/database.md)). Sign-in, profile, kitchen settings, addresses, menu, cart, coupon, order, cash-on-delivery, own-delivery and live tracking APIs are built.
The customer app's screens are built on those APIs (see below). Its main flows have been tried on an iOS
simulator and on a physical Android phone against a local backend. The delivery partner app is Android only and its
main flows have been tried on a physical phone. The admin dashboard's screens are built (see below) and have been
tried in a browser against a local backend. Online payment (Razorpay) and third-party delivery are
switched off.

## You need

JDK 17 or newer, Docker Desktop (running), Node 24, and pnpm (`corepack enable`, or prefix commands with `npx pnpm@12.25.1`).
Mobile builds also need Xcode with an iOS Simulator runtime and CocoaPods (iOS), or Android Studio (Android).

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

The kitchen shows as closed and refuses addresses until the admin saves settings (hours, kitchen location, radius,
charges, tax rate) on the dashboard's Settings screen.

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

These commands build and install a development build. iOS needs Xcode and CocoaPods; Android needs the Android
SDK (install it from Android Studio). The customer app has been built and run on an iOS 27.2 simulator (iPhone 17),
using `expo prebuild` and an Xcode build rather than the one-step command below. Both apps have had an Android debug
build with `expo prebuild` and Gradle.

Customer app on an Android 13 phone, passed: mobile sign-in (wrong and right code), registration, current-location
address with the outside-delivery-area notice, typed-address lookup (with location permission on),
add-ons, cart, coupon, cash order, live tracking through to Delivered, session kept after restart, and the completed
order in history. Not tried there: order details, reorder, reviews, cancelling, profile, sign-out and account
deletion.

Android's address lookup needs location permission, so on Android the app also asks for it when a typed address
has to be looked up, and says so if it is refused; a new address cannot be saved there without it. iOS does not
ask for this. Covered by unit tests; not yet re-tried on the phone.

```bash
pnpm --filter @abhikitchen/customer ios
```

```bash
pnpm --filter @abhikitchen/delivery android
```

Without those tools, the customer app may also run in the Expo Go app on a phone (not tried):

```bash
pnpm --filter @abhikitchen/customer start --go
```

On a real phone, copy the app's `.env.example` to `.env` and set `EXPO_PUBLIC_API_URL`, and set the backend's
`PUBLIC_BASE_URL` to the same computer address so pictures load.

## Customer app

Screens: splash, sign-in and registration by mobile or email code; home with banners, offers, categories,
featured and popular dishes; categories, menu and search with a veg filter; dish details with add-ons; cart and
coupons; addresses with a delivery-area check; checkout, payment (cash on delivery) and confirmation; live
tracking with the delivery code; order history, details, cancel and reorder; reviews; notifications and
promotional consent; profile, contact verification, sign-out and account deletion.

| Setting (`apps/customer/.env`) | Purpose |
|---|---|
| `EXPO_PUBLIC_API_URL` | Backend address. Defaults to port 8095 on this computer (`10.0.2.2` on the Android emulator) |
| `EXPO_PUBLIC_PRIVACY_URL` | Published privacy policy. Until set, Profile says it is not published |
| `GOOGLE_MAPS_ANDROID_API_KEY` | Android maps in your own builds. Read at build time |

Tried on the iOS simulator: mobile-code sign-in and registration, home, an address from the current location,
dish add-ons including editing a cart line, coupon, cash-on-delivery order, live tracking through to delivered,
staying signed in after a restart, order history, reorder, profile and sign-out. Not tried there: email sign-in,
a wrong code, an address outside the delivery area, moving the map pin, searching a typed address, reviews, order
cancellation, the offers tab, notifications, promotional consent, search, the veg filter, the categories screen,
quick add, profile editing and account deletion.

To try it, first save the kitchen settings and add a category and a dish in the admin dashboard.
With `OTP_LOG_CODES=true`, sign-in codes are in the backend log. An order moves forward only when the admin and
delivery partner act on it.

Limits:
- Addresses use the phone's location or its built-in address lookup. There is no address search suggestion list.
- Sign-in is required before browsing the menu. Light theme only.
- `expo-location` is pinned to 58.0.23, one patch behind what `expo-doctor` expects, because of the
  workspace's minimum package age. Update it later.

## Delivery partner app

Android only. Screens: sign-in by mobile code; dashboard with the online switch; new delivery (accept or decline
with a reason); delivery details; pickup; directions (opens the phone's maps app); live tracking; cash collection
and the customer's delivery code; history with earnings; profile and sign-out. The admin creates and approves
partners, and assigns each delivery (see Delivery and tracking).

| Setting (`apps/delivery/.env`) | Purpose |
|---|---|
| `EXPO_PUBLIC_API_URL` | Backend address. Defaults to port 8095 on this computer (`10.0.2.2` on the Android emulator) |
| `EXPO_PUBLIC_PRIVACY_URL` | Published privacy policy. Until set, Profile says it is not published |
| `GOOGLE_MAPS_ANDROID_API_KEY` | Maps inside the app. Read at build time. Without it the maps are left out |

Location is shared only from acceptance until the delivery ends, about every 7 seconds, by an Android foreground
service with a visible notification. It does not ask for "allow all the time". Positions that cannot be sent wait
in memory (about an hour's worth) and are sent when the connection returns.

Checked so far: type checks, unit tests, the Android JavaScript bundle, and a debug build run on a physical
Android 13 phone against a local backend with test data. Passed on the phone: sign-in (wrong and right code), going
offline and online, a new delivery appearing, accept and decline, the location prompt, pickup, positions sent while
the app was in the background, positions held while the server was stopped and sent afterwards, cash collection,
wrong and right delivery code, location sharing stopping at completion, history, and sign-out.
Not tried on a device: the "Open directions" button and the directions screen, refusing the location permission,
maps (no key), a release build, and the Android emulator.

Limits:
- There is no phone push, so new deliveries appear only while the app is open (checked every 10 seconds).
- Partners sign in by mobile code only, and no SMS provider is chosen yet, so real partners cannot sign in.
- Positions still waiting to be sent are lost if Android closes the app.
- Earnings are shown per delivery. There are no payouts, bonuses or totals.

## Admin dashboard

Sign in at http://localhost:5180 with the first admin's email and password (see Sign-in settings). Screens:
dashboard; orders and order details; kitchen board; food items, categories and add-ons; delivery assignments,
partners (with delivery history) and third-party delivery (nothing to set up until a provider is signed); coupons
and offer banners; customers; payments, cash reconciliation and refunds; reports; business settings and kitchen
staff. Alerts raised by the server are in the side menu. Kitchen staff see only the kitchen board and order details,
without customer, address, payment or delivery information.

`VITE_API_URL` in `admin/.env` sets the backend address (default http://localhost:8095). The backend's
`CORS_ALLOWED_ORIGINS` must name the dashboard's address. The refresh token is an HttpOnly, SameSite cookie, so in
production the dashboard and the API need to be on the same site (for example `admin.` and `api.` of one domain).

The admin order responses carry the latest delivery assignment, and the admin payment list carries the order number
and customer.

Tried in a browser against a local backend with test data: admin sign-in and sign-out; dashboard; taking a delivery
back and assigning it again; the assignments list updating after a delivery was completed; cash reconciliation;
reports with one delivered order; adding a food item with a picture and an add-on; adding a coupon; adding and
approving a partner; partner history; saving settings; adding a kitchen staff member and signing in as them;
accepting an order; and a phone-width check of the dashboard, kitchen board and order details.
Not tried in a browser: creating or editing categories, add-ons and banners; editing existing items; deleting
anything; switching items, coupons or staff off; rejecting or cancelling an order; "Could not deliver"; declining or
deactivating a partner; customer details; alerts with something in them; and first-time settings on an empty database.

Limits:
- Light theme only. On narrow screens, tables and the kitchen board scroll sideways.
- The dashboard has no password reset or change screen.
- Assignment screens list up to 100 partners and 100 orders per delivery stage.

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
- SMS provider for mobile codes, a published privacy policy, an Android maps key, final logo and app icon.
- App identifiers `com.abhikitchen.customer` and `com.abhikitchen.delivery` are provisional; confirm before store registration.
