# AZi VPN Backend

This backend folder is isolated inside the standalone `AZi-VPN` repository. It is not part of AZi Wish or the messenger project.

## Implemented foundation

- Shared user identity is intended to use Supabase Auth email confirmation.
- `database/schema.sql` defines monthly plans, gateways, subscriptions, devices, and usage sessions.
- Row Level Security restricts personal records to their owner.
- Client roles can read plans and their own records, register pending devices, and remove their own devices.
- Only trusted server-side code may activate subscriptions, approve devices, change gateway state, or write usage totals.
- No server private key, WireGuard private peer key, payment secret, or service-role key belongs in a mobile app or Git repository.

## Important configuration notes

The schema is intended for a dedicated AZi VPN Supabase project. Do not apply it to an unrelated project. The only Supabase project currently visible to the connected account is named `public.azi_notifications`; it has not been modified because its purpose is not confirmed as the AZi VPN backend.

The Supabase Data API no longer automatically exposes newly created tables on newer projects. The schema includes explicit table grants and RLS policies. Confirm the project's Data API settings before testing client access.

## Plans

The three product identifiers are reserved:

- `azi-data-monthly`
- `azi-unlimited-monthly`
- `azi-dedicated-monthly`

Prices are deliberately unset. The data allowance is a provisional 50 GB value and must be confirmed against real gateway capacity before launch. Unlimited must be marketed only with clearly published fair-use and capacity terms.

## API responsibilities

Mobile apps authenticate with Supabase Auth and use the user's short-lived access token. The shared identity works across Android and iOS.

A trusted provisioning service still needs to be implemented to:
1. Validate an active subscription and plan quota.
2. Enforce a per-account device limit.
3. Generate WireGuard peer credentials on the gateway or a secure provisioning host.
4. Return only the client configuration to the authenticated device.
5. Keep server private keys and service credentials server-side.
6. Revoke peers when a device is removed or a subscription expires.

Payment provider webhooks must update subscription state only after signature verification. Never let a mobile client mark its own subscription as paid.

## Deployment status

The SQL schema is committed as source code, but it has not been applied to a database. No dedicated AZi VPN Supabase project has been confirmed, and no production auth, email sender, billing, gateway, or provisioning secrets have been configured. A real VPN connection is not available until those systems are provisioned and tested.


## Android email OTP client status

The Android app now contains a Supabase Auth email one-time-code client and a sign-in card. It calls the Supabase Auth `/auth/v1/otp` and `/auth/v1/verify` endpoints using the configured project URL and publishable key. The card remains disabled until both values point to the dedicated AZi VPN project.

Before testing, enable email authentication in Supabase and configure the email template to include the six-digit `{{ .Token }}` code. Confirm the SMTP/email delivery settings for the project. The current Android implementation keeps the returned session in memory only; encrypted persistent token storage, refresh, sign-out, iOS parity, and end-to-end tests are still outstanding.


## Android secure session storage

The Android client stores the Supabase access and refresh tokens encrypted with AES-256-GCM. The AES key is generated and held by Android Keystore; only the IV and ciphertext are stored in private app preferences. On app launch the client decrypts the cached session and attempts a Supabase refresh-token exchange. Signing out clears the encrypted session. Android backup is disabled in the manifest so ciphertext is not restored without its device-bound Keystore key.

This protects tokens at rest on the device; it does not replace TLS, server-side authorization, short-lived access tokens, or secure handling of credentials in backend services. A device compromise can still expose data while the app is running. The current session handling is Android-only; equivalent iOS Keychain storage and end-to-end device testing remain outstanding.
