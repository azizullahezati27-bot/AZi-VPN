# AZi VPN

AZi VPN is an Android-first VPN client project using the WireGuard tunnel backend.

## Current implementation
- Kotlin + Jetpack Compose Android application scaffold
- Import a WireGuard `.conf` tunnel profile
- Request Android VPN permission
- Start and stop a tunnel through WireGuard GoBackend

## Requirements
- Android Studio (current stable)
- JDK 17
- Android SDK 35

## Build
Open this repository in Android Studio and allow Gradle sync. Then build the `app` module.

## Important
This client does not include VPN servers. To connect, import a valid WireGuard configuration supplied by a VPN server that you operate or are authorized to use. Never commit private keys or tunnel configuration files to this public repository.

## Cross-platform direction
Android and iOS share one AZi account and a backend-controlled subscription entitlement. The Android client remains Kotlin + Jetpack Compose. The planned iOS client is native Swift + SwiftUI using Apple's Network Extension / Packet Tunnel APIs with an approved WireGuard implementation.

See [the shared-account and iOS delivery specification](docs/SHARED-ACCOUNT-ANDROID-IOS.md) and [the product implementation plan](docs/AZI-VPN-PRODUCT-PLAN.md).

## Planned work
1. Verify and test the Android build and current WireGuard tunnel lifecycle.
2. Build the shared authentication, plans, subscription, device, gateway, and usage APIs.
3. Provision authorized WireGuard gateways and secure upstream internet capacity.
4. Implement iOS Network Extension, signing, and physical-device tests.
5. Complete billing, privacy, support, and legal checks before public release.

## Separate platform and gateway folders
- `server/wireguard/`: standalone WireGuard gateway deployment configuration and setup notes.
- `ios/`: isolated iOS Network Extension implementation requirements and delivery gates.
- `.gitignore`: prevents local VPN secrets and generated peer configurations from being committed.

## Backend foundation
- [Backend schema and security model](backend/README.md)
- [Shared Android/iOS API contract](backend/API-CONTRACT.md)
- [PostgreSQL schema](backend/database/schema.sql)

The backend schema is source code only and has not been applied to a live database. See the backend README before deployment.
