# AZi VPN API Contract (v1)

Both native clients use the same account and subscription authority.

Base URL: the dedicated AZi VPN backend URL, to be configured after its project is created.

Authentication: Supabase Auth access token in `Authorization: Bearer <access-token>`. Never send a service-role key from a client.

## Read endpoints

- `GET /v1/plans` — active monthly plans and published prices/allowances.
- `GET /v1/me` — authenticated account and current entitlement summary.
- `GET /v1/devices` — devices owned by the authenticated user.
- `GET /v1/usage?from=...&to=...` — usage totals for the authenticated user.

## Device lifecycle

- `POST /v1/devices` — submit platform, display name, and WireGuard public key; device begins as pending.
- `POST /v1/devices/{id}/provision` — trusted service checks subscription, device cap, gateway health, and quota before issuing a client profile.
- `DELETE /v1/devices/{id}` — revoke the user's own device and remove its peer from the gateway.

## Subscription lifecycle

- `POST /v1/subscriptions/checkout` — create a checkout session using a supported store/payment provider.
- `POST /v1/webhooks/{provider}` — verify provider signature, then update subscription state server-side.
- `GET /v1/subscriptions/current` — read the server-confirmed entitlement.

## Security rules

- Derive user identity from the validated access token, never from a caller-supplied user ID.
- Enforce ownership on every device and usage request.
- Never trust a client-reported payment state, byte count, gateway state, or subscription status.
- Do not return gateway private keys or another device's tunnel profile.
- Rate-limit authentication, provisioning, and checkout.
- Log security events without logging access tokens, private keys, or full tunnel configurations.

These routes define the contract; they are not claimed to be deployed endpoints yet.
