# AZi VPN — Shared Account and iOS Delivery Specification

## Product decision
Android and iOS use one AZi account and one subscription entitlement. A customer signs in with the same verified email on either platform. A subscription purchased through an approved channel is checked by the backend and grants the same plan entitlement on both clients, subject to the payment platform's rules.

## Shared identity and entitlement model
The backend is the source of truth. Minimum records:
- `users`: stable user ID, verified email, account status, created timestamp.
- `plans`: stable plan ID (`data`, `unlimited`, `dedicated`), public description, configured limits and availability.
- `subscriptions`: user ID, plan ID, status, start/end/renewal timestamps, billing-provider reference.
- `devices`: user ID, platform, device identifier, last-seen timestamp, revocation status.
- `usage_sessions`: user ID, gateway ID, start/end timestamps, bytes in/out.
- `gateways`: region, public endpoint metadata, health and capacity status. Never expose gateway private keys.

The API must return the same entitlement for the same user regardless of Android or iOS. Enforce session/device limits on the server, not in client-only code.

## Authentication and security
- Use verified email authentication with short-lived access tokens and rotating refresh tokens.
- Store tokens in Android Keystore-backed storage and iOS Keychain.
- Require TLS for every API request.
- Do not store payment-card details or WireGuard private keys in the app database.
- Provision per-device WireGuard credentials through an authenticated, short-lived flow; support revocation.
- Rate-limit sign-in, recovery, provisioning, and usage endpoints.
- Provide account deletion and a clear privacy/retention policy.

## Subscription and cross-platform billing
- Keep plan IDs and entitlements platform-neutral.
- Verify every payment server-side through provider webhooks and reconcile renewals, refunds, chargebacks, and cancellations.
- On iOS, use Apple's required in-app purchase flow for digital subscriptions where App Store rules require it. On Android, comply with Google Play billing requirements where applicable.
- Do not assume a purchase made in one store can automatically be sold or restored in another. The backend may recognize a valid existing entitlement, while each storefront's rules govern purchase, restore, and management.
- Show renewal date, status, cancellation instructions, and plan limits on both clients.

## Android client
- Native Kotlin + Jetpack Compose.
- Existing WireGuard GoBackend integration.
- Implement login, plan catalog, entitlement display, secure provisioning, server selection, connection lifecycle, usage, support, and account deletion.
- Build and test debug/release variants; produce an APK only after CI build and device testing pass.

## iOS client
- Native Swift + SwiftUI.
- Use Network Extension with the Packet Tunnel Provider entitlement and a supported WireGuard implementation.
- Add the required Network Extension capability, provisioning profile, signing certificate, App ID configuration, and App Store Connect setup.
- Implement the same account, plan, entitlement, server, usage, support, and deletion flows as Android.
- Test on physical iPhones and through TestFlight. An installable IPA cannot be promised until Apple signing and entitlement approval are configured.

## Shared service API (initial contract)
- `POST /v1/auth/register`, `POST /v1/auth/login`, `POST /v1/auth/refresh`
- `GET /v1/me`, `DELETE /v1/me`
- `GET /v1/plans`, `GET /v1/me/subscription`
- `POST /v1/billing/verify` (server-to-server verification only; never trust client claims)
- `GET /v1/gateways`
- `POST /v1/devices/provision`, `DELETE /v1/devices/{deviceId}`
- `POST /v1/sessions`, `POST /v1/sessions/{sessionId}/stop`
- `GET /v1/me/usage`

All endpoints require authentication except registration, login, and public plan listing. Billing webhooks must be separately authenticated and idempotent.

## Release gates
1. Backend and test environment exist; no hard-coded fake subscription state.
2. Android and iOS authenticate against the same backend and return identical entitlement state.
3. Gateway provisioning, key rotation, revocation, and usage accounting pass security tests.
4. Real upstream internet capacity and operating permissions are secured for each advertised region.
5. Android CI build and physical-device VPN tests pass.
6. iOS Network Extension entitlement, signing, physical-device tests, and TestFlight review pass.
7. Pricing, fair-use rules, cancellation, privacy, support, and local legal requirements are reviewed before public launch.

## Explicit limitations
A VPN tunnel does not create an internet connection. Users still need Wi-Fi or mobile data to reach an AZi gateway. Data, Unlimited, and Dedicated are product tiers, not three different internet networks. Availability and performance depend on contracted upstream capacity and gateway health.


## Android backend configuration (implemented scaffold)

The Android Gradle build reads these values from Gradle properties first, then environment variables:

- `AZI_SUPABASE_URL`
- `AZI_SUPABASE_PUBLISHABLE_KEY`

For local development, add them to the developer's untracked `local.properties` file or provide them as CI environment variables. Do not commit `local.properties`, access tokens, service-role keys, or private gateway credentials. The mobile app must use only the project's publishable key and rely on Auth plus RLS for authorization.

The Android `SupabaseClientConfig` guard reports whether the dedicated project configuration is present. It does not create an account or authenticate a user yet. Actual email sign-in, confirmation, password recovery, token storage, and shared entitlement requests remain the next implementation stage and require a dedicated AZi VPN Supabase project.
