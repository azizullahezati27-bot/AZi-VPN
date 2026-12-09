# AZi VPN for iOS

The iOS client belongs to this AZi-VPN repository and shares the AZi VPN account and subscription service with Android. It must not be placed inside the AZi Wish or messenger projects.

## Native implementation

- Swift and SwiftUI for the application interface.
- Apple Network Extension with a Packet Tunnel Provider for VPN lifecycle.
- A maintained WireGuard implementation integrated according to its licensing and Apple platform requirements.
- Secure Keychain storage for credentials and tunnel configuration.
- Backend-issued, device-scoped tunnel profiles; never embed server private keys in the app.

## Required before a real iOS build

- An Apple Developer account controlled by the app owner or responsible adult.
- Network Extension capability and provisioning profile approval.
- Signing certificates and an App ID configured for the packet tunnel extension.
- Physical-device testing, TestFlight validation, privacy disclosures, and App Store review.

## Status

This folder documents the isolated iOS implementation target. The iOS app and Packet Tunnel extension have not yet been implemented or signed. The Android client and iOS client will use the same backend identity and entitlement API, but each platform must follow its own store billing and platform rules.
