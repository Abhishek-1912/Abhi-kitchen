# Abhi Kitchen: WhatsApp ordering (PRD addition)

3 December 2026 · **Deferred: to be built last** · Nothing here is built.

Decided 3 December 2026: WhatsApp ordering comes after the rest of the platform, once WhatsApp API access and
Meta pricing are in hand. The approach and the decisions below are not yet approved. Recheck Meta rules and prices then.

## Why

Some customers will not install an app. A flyer offers two doors: **install the app** or **order on WhatsApp**.
Both reach the same kitchen, menu, prices and reports.

**Goals:** order and pay without installing anything; one order system; a person is easy to reach.

**Not in this addition:** free-text AI chatbot, wallet, voice ordering, a chat inbox inside the admin,
a web ordering site, live map on WhatsApp.

**Failure looks like:** a second order system to manage, different prices by accident, or customers stuck in a bot.

## Approaches

| | How it works | Good | Cost |
|---|---|---|---|
| **A. Automated ordering in the chat (recommended)** | Menu, cart, address and payment choice happen in WhatsApp, driven by our backend | Truly no install; kitchen gets clean orders | Most build work; Meta setup and message charges |
| B. Chat sends a web ordering link | Customer orders on a web page | Richer menu screen | Needs a whole new web app; customer leaves WhatsApp |
| C. Staff take orders by hand | Free WhatsApp Business app; staff type orders in | Fastest to start | Needs a manual order screen; slow and error-prone at rush hour |

**Recommended: A**, connected directly to Meta's WhatsApp Business Platform (no middleman provider).

## Customer journey

1. Flyer QR code opens a chat with "Hi" already typed (`https://wa.me/91XXXXXXXXXX?text=Hi`).
2. Reply offers **Order food**, **Repeat last order**, **Track my order**, **Talk to us**, plus privacy policy and terms links.
3. First time: confirm name. The sender's number identifies the customer, so no OTP is asked.
   If WhatsApp hides the number behind a username, ask the customer to share it before ordering.
4. Choose category, dish, add-ons and quantity using WhatsApp's buttons, lists or in-chat forms.
5. Address: pick a saved one, or share a location pin and type house number and landmark. Service radius is checked.
6. Bill shows subtotal, tax, delivery fee, discount and total. A coupon code can be typed.
7. Pay by **Razorpay payment link** (UPI or card) or **cash on delivery**. Online orders are placed only after
   Razorpay confirms to our server. A screenshot or "I paid" message counts for nothing.
8. Status messages: accepted, preparing, out for delivery, delivered, cancelled, refund.
9. The delivery OTP is sent only to the ordering customer's chat.
10. After delivery, ask for a 1 to 5 rating.

Tracking in this version is status messages, plus the provider's tracking link for third-party delivery.
The live map stays an app feature.

**Talk to us** gives the support phone number. Meta requires a clear route to a person when a business automates replies.

## Rules

- Same menu, availability, prices, coupons, operating hours, minimum order and cancellation rules as the app.
  The backend prices every order.
- One customer account per phone number, shared with the app, including cart, addresses and history.
- Promotional messages only after a separate opt-in; "STOP" ends them.
- Outside 24 hours since the customer's last message, only Meta-approved templates can be sent.
- An unfinished chat order expires; prices and availability are rechecked at confirmation.

## Changes to the approved design

| Area | Change |
|---|---|
| Database (new migration) | `orders.channel` (`APP` or `WHATSAPP`, default `APP`); `whatsapp_conversations` (customer, current step, selected address, last inbound time, marketing opt-in); `whatsapp_messages` (unique Meta message id, so repeats are ignored) |
| Backend | New `whatsapp` module for the conversation; Meta client inside `integrations`; sending goes through `outbox_events` |
| API | `GET /webhooks/whatsapp` (Meta setup check) and `POST /webhooks/whatsapp` (signature verified) |
| Payments | Add Razorpay payment links and their webhook events |
| Admin | WhatsApp label and filter on orders; app versus WhatsApp split in reports |
| Apps | No change |

## Costs and setup

- Meta charges per delivered business message. Each number gets **1,000 free service messages a month**;
  after that they are charged, and without a payment method on file they stop
  ([Meta pricing](https://developers.facebook.com/docs/whatsapp/pricing)). Utility and authentication messages are charged.
- Secondary sources quote India rates of about ₹0.115 per service or utility message and ₹0.86 per marketing
  message, before GST. **I could not confirm these on Meta's page.** Check Meta's INR rate card.
- At those rates, an order using 20 charged messages would cost about ₹2.30 plus GST. The message count is my assumption.
- Razorpay fees apply to online payments.
- You need: a Meta business account and verification, a dedicated phone number, an approved display name,
  approved message templates, a payment method in Meta billing, and public privacy and terms pages
  ([messaging policy](https://whatsappbusiness.com/policy/)).

## Schedule (my estimate)

About **2 to 3 extra weeks**, built after ordering and payments work, taking the plan from 18 to about 20 or 21 weeks.
The alternative is to launch the apps first and add WhatsApp afterwards. Start Meta verification early either way.

## Done when

- A new customer can order by COD and by payment link from "Hi" to delivery.
- The order appears on the kitchen board marked WhatsApp, with the same total the app would charge.
- Repeated Meta or Razorpay webhooks create no duplicate order or payment.
- Unpaid links expire; out-of-area addresses and unavailable dishes are refused.
- OTP is sent to no one else; marketing is never sent without opt-in.

## Flyer wording (draft)

> **Abhi Kitchen. Order your way.**
> Get the app [QR] · Or just say "Hi" on WhatsApp [QR]

Check marketplace terms before placing flyers inside Zomato or Swiggy orders.

## Your decisions

| # | Question | My recommendation |
|---|---|---|
| W1 | When to build | Before launch, accepting the extra weeks |
| W2 | Same prices on app and WhatsApp? | Yes |
| W3 | Perk for app users | Live map and easy browsing; decide on app-only coupons later |
| W4 | Languages | English first |
| W5 | Who answers "Talk to us" | Kitchen support phone during opening hours |
| W6 | WhatsApp number | A new number used only for orders |

## Left to the builder

Choice between lists and in-chat forms after checking Meta's current limits, message wording, and timeouts.
