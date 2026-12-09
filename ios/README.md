# AZi VPN for iOS

The iOS client belongs to this AZi-VPN repository and shares the AZi VPN account and subscription service with Android. It must not be placed inside the AZi Wish or messenger projects.

## Source scaffold added

- `AZiVPNApp/AZiVPNApp.swift`: SwiftUI application entry point.
- `AZiVPNApp/ContentView.swift`: initial AZi VPN home screen and plan descriptions.
- `PacketTunnel/PacketTunnelProvider.swift`: Network Extension lifecycle scaffold.

The Connect control is deliberately disabled. The Packet Tunnel provider returns an explicit not-configured error. This prevents the interface from pretending that a working VPN tunnel exists.

## Native implementation requirements

- Swift and SwiftUI for the application interface.
- Apple Network Extension with a Packet Tunnel Provider for VPN lifecycle.
- A maintained WireGuard implementation integrated according to its licensing and Apple platform requirements.
- Secure Keychain storage for credentials and tunnel configuration.
- Backend-issued, device-scoped tunnel profiles; never embed server private keys in the app.

## Required before a real iOS build

- An Apple Developer account controlled by the app owner or responsible adult.
- Network Extension capability and provisioning profile approval.
- Signing certificates and an App ID configured for the packet tunnel extension.
- An Xcode project with the app and packet-tunnel targets and correct entitlements.
- Physical-device testing, TestFlight validation, privacy disclosures, and App Store review.

## Status

The Swift source scaffold is committed, but an Xcode project, WireGuard engine integration, signing, and device tests are not complete. This is not yet a buildable or installable iOS app. The Android client and iOS client will use the same backend identity and entitlement API, but each platform must follow its own store billing and platform rules.

No live VPN server, production subscription service, or operational internet capacity is provisioned.


## iOS authentication/session source foundation

- `AZiKeychainSessionStore.swift` stores the session in the iOS Keychain with `WhenUnlockedThisDeviceOnly` accessibility.
- `AZiSupabaseAuthClient.swift` provides email OTP request, code verification, and refresh-token exchange using URLSession.
- Supply only the Supabase project URL and public publishable key from the app build configuration. Never embed a service-role key.
- These source files are not yet wired into the SwiftUI screen or validated in an Xcode build. Keychain persistence is not a substitute for server-side authorization, TLS, or a production-ready device provisioning flow.

## iOS email sign-in UI integration

- The SwiftUI home screen now provides email OTP request and six-digit code verification.
- Verified sessions are saved to Keychain; app launch attempts a refresh-token exchange and saves the rotated session.
- Sign-out clears the local Keychain session.
- Configure `AZI_SUPABASE_URL` and `AZI_SUPABASE_PUBLISHABLE_KEY` as app Info.plist build settings. Do not use a service-role key.
- This UI source still needs to be included in a real Xcode app target and tested on an iOS device. No Xcode project or signed iOS build is present yet.
