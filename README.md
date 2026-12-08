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

## Planned work
1. Verify and test the Android build.
2. Add secure account and subscription services.
3. Add server provisioning, health checks, and a global server directory.
4. Add privacy-preserving free-tier advertising and paid subscriptions.
