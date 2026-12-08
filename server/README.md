# First AZi VPN server

This bootstrap is for a **fresh Ubuntu 24.04 LTS VPS with a public IPv4 address**. It creates one WireGuard server and one Android client profile.

## Suggested pilot capacity

Start with 1 vCPU and 1 GB RAM for a small technical pilot. This is not a capacity promise: real VPN throughput depends mainly on CPU/network limits, provider traffic policy, routing, and concurrent users. Increase capacity after load testing.

Vultr currently lists a 1 vCPU / 1 GB Cloud Compute plan at $5/month, with hourly billing up to the monthly cap. Delhi NCR and Singapore are listed Vultr regions; test latency and route quality from the target users before choosing. Prices and availability can vary by region. See [Vultr Cloud Compute](https://www.vultr.com/pricing/) and [Vultr regions](https://www.vultr.com/features/datacenter-locations/).

## Provisioning checklist

1. Create a VPS with Ubuntu 24.04 LTS and a public IPv4 address.
2. Choose Delhi NCR as the first test region for users in/near Afghanistan, if available for the selected plan. Compare Singapore if Delhi is unavailable or has poor routing.
3. Add a provider firewall rule for inbound **UDP 51820**. Keep SSH (usually TCP 22) restricted to your own IP where practical. Do not expose other ports.
4. Connect to the server over SSH and upload/run `install-wireguard.sh` as root.
5. The script creates server secrets under `/etc/wireguard` and the Android client profile under `/root/azi-android-1.conf` (or the chosen client label).
6. Transfer the client profile to the Android phone using a secure channel. Do not commit it to GitHub, send it in public chat, or put private keys in app source code.
7. Verify on the server with `sudo wg show`. A successful handshake and increasing transfer counters indicate peer traffic.

## Run the bootstrap

From the repository root on the VPS, after transferring the script:

```bash
sudo bash install-wireguard.sh
```

The script enables IPv4 forwarding and starts `wg-quick@wg0`. It does not configure a provider firewall; that must be done in the VPS dashboard.

## Security and production notes

- Keep the server private key only on the server. Keep each client private key only on that client.
- Issue a distinct peer key and tunnel address for every customer/device. Never reuse the pilot Android profile for multiple users.
- This is a single-server engineering pilot, not a production global VPN service. Before public launch, add automated peer provisioning/revocation, abuse handling, monitoring, backups, privacy policy, support, capacity controls, and independent security review.
- Confirm the provider's acceptable-use policy and local laws before offering a commercial VPN service.
