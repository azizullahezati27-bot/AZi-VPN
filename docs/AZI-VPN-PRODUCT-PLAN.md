# AZi VPN — Product and Implementation Plan

## Product direction

AZi VPN is a standalone Android-first VPN service. It is a paid connectivity service built on top of real internet capacity purchased from licensed or otherwise authorized upstream providers. A VPN tunnel does not create internet access by itself: a device still needs an underlying connection (mobile data, Wi-Fi, or another network) to reach an AZi VPN gateway.

## Three subscription choices

The app will present three clear plans. Prices, data allowances, speeds, coverage, and availability must be configured only after AZi has signed upstream connectivity agreements and measured operating costs.

1. **AZi Data Plan** — A monthly subscription that includes a defined data allowance and access to AZi VPN gateways. Show remaining data and renewal date.
2. **AZi Unlimited Plan** — A fixed monthly subscription with no stated volume cap, subject to transparent fair-use, congestion-management, and local-provider limitations. Do not advertise it as unlimited until capacity and provider terms support that promise.
3. **AZi Dedicated Plan** — A higher-tier service with priority capacity or a dedicated gateway where available. This is not a separate mobile network and does not work without an underlying connection.

All plans must disclose coverage, speed expectations, data rules, renewal/cancellation terms, and any restrictions before payment.

## Android application scope

- Account creation and sign-in.
- Plan comparison and subscription status.
- Secure checkout through an approved payment provider.
- Server/region selection based on live availability.
- Connect/disconnect controls and Android VPN permission flow.
- Connection status, session duration, and data usage.
- Clear error states when the device has no underlying internet, the subscription is inactive, or a gateway is unavailable.
- Privacy policy, terms, support, and account deletion.

## Service architecture

- **Android client:** Kotlin, Jetpack Compose, Android VPN APIs, and the existing WireGuard tunnel backend.
- **Control plane:** authenticated API for accounts, plans, entitlements, server directory, and usage records.
- **VPN gateways:** WireGuard servers deployed in approved locations, with health checks, capacity limits, key rotation, and operational monitoring.
- **Internet upstream:** written agreements with internet transit, data-center, or telecom providers. AZi must procure and pay for this capacity.
- **Billing:** payment-provider webhooks update subscription entitlements. Never trust a client-side payment-success screen as proof of payment.
- **Security:** keep private keys and server credentials off the Android client and out of Git; use TLS, least-privilege access, secure secret storage, and documented retention limits.

## Delivery phases

1. **Foundation:** audit and build the current Android scaffold; confirm WireGuard connect/disconnect on a test gateway.
2. **Backend:** implement authentication, plan catalog, subscription entitlements, server directory, and usage accounting.
3. **Commercial readiness:** secure upstream capacity, gateway locations, payment-provider approval, support process, privacy policy, and local legal review.
4. **Pilot:** test with a small group, measure real throughput and reliability, validate billing and cancellation, and fix security issues.
5. **Public release:** publish only after capacity, support, payment, privacy, and operational checks pass.

## Launch blockers

- No VPN gateway or upstream internet capacity is included merely by building the Android app.
- Subscription prices cannot be responsibly fixed until provider costs, payment fees, taxes, and expected usage are known.
- Do not promise internet access when the device has no underlying network connection.
- Do not claim unlimited service until the upstream contract and measured capacity can support it.
- Never commit WireGuard configuration files, private keys, payment secrets, or production credentials to this repository.

## Initial acceptance criteria

- A test account can sign in and see the three plans.
- An inactive subscription cannot start a paid gateway session.
- A valid subscription can connect to a healthy test gateway using a protected WireGuard configuration.
- The app reports no-underlying-network and unavailable-gateway errors accurately.
- Usage and subscription state are read from the backend, not fabricated locally.
- Disconnect, cancellation, and account deletion work and are documented.
