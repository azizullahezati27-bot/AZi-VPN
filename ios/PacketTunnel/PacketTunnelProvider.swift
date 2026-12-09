import NetworkExtension

/// Extension lifecycle scaffold only.
/// A maintained WireGuard tunnel engine must be integrated before this provider can carry traffic.
final class PacketTunnelProvider: NEPacketTunnelProvider {
    override func startTunnel(
        options: [String: NSObject]?,
        completionHandler: @escaping (Error?) -> Void
    ) {
        let error = NSError(
            domain: "com.azi.vpn.PacketTunnel",
            code: 1,
            userInfo: [
                NSLocalizedDescriptionKey:
                    "AZi VPN tunnel engine is not configured. No VPN connection was started."
            ]
        )
        completionHandler(error)
    }

    override func stopTunnel(
        with reason: NEProviderStopReason,
        completionHandler: @escaping () -> Void
    ) {
        completionHandler()
    }
}
