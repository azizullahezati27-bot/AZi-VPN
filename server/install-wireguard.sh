#!/usr/bin/env bash
set -euo pipefail

# AZi VPN - first WireGuard server bootstrap
# Target: a fresh Ubuntu 24.04 LTS VPS with a public IPv4 address.
# Run as root: sudo bash install-wireguard.sh
# Secrets are created only under /etc/wireguard and /root, never in this repo.

if [[ "${EUID}" -ne 0 ]]; then
  echo "Run this script as root (sudo)." >&2
  exit 1
fi

if ! grep -qi "Ubuntu" /etc/os-release || ! grep -q '24.04' /etc/os-release; then
  echo "This bootstrap currently supports Ubuntu 24.04 LTS only." >&2
  exit 1
fi

read -r -p "Server public IPv4 address: " SERVER_IPV4
if ! python3 -c 'import ipaddress,sys; ipaddress.IPv4Address(sys.argv[1])' "$SERVER_IPV4" 2>/dev/null; then
  echo "Enter a valid public IPv4 address." >&2
  exit 1
fi

read -r -p "Client label [android-1]: " CLIENT_LABEL
CLIENT_LABEL="${CLIENT_LABEL:-android-1}"
if [[ ! "${CLIENT_LABEL}" =~ ^[A-Za-z0-9_-]{1,32}$ ]]; then
  echo "Use 1-32 letters, numbers, underscores, or hyphens for the client label." >&2
  exit 1
fi

apt-get update
DEBIAN_FRONTEND=noninteractive apt-get install -y wireguard wireguard-tools iptables

install -d -m 700 /etc/wireguard
umask 077

SERVER_PRIVATE_KEY="$(wg genkey)"
SERVER_PUBLIC_KEY="$(printf '%s' "$SERVER_PRIVATE_KEY" | wg pubkey)"
CLIENT_PRIVATE_KEY="$(wg genkey)"
CLIENT_PUBLIC_KEY="$(printf '%s' "$CLIENT_PRIVATE_KEY" | wg pubkey)"

WAN_IFACE="$(ip -4 route list default | awk '{print $5; exit}')"
if [[ -z "$WAN_IFACE" ]]; then
  echo "Could not detect the default network interface." >&2
  exit 1
fi

cat > /etc/wireguard/wg0.conf <<EOF
[Interface]
Address = 10.66.66.1/24
ListenPort = 51820
PrivateKey = ${SERVER_PRIVATE_KEY}
SaveConfig = false
PostUp = iptables -A FORWARD -i %i -j ACCEPT; iptables -A FORWARD -o %i -j ACCEPT; iptables -t nat -A POSTROUTING -o ${WAN_IFACE} -j MASQUERADE
PostDown = iptables -D FORWARD -i %i -j ACCEPT; iptables -D FORWARD -o %i -j ACCEPT; iptables -t nat -D POSTROUTING -o ${WAN_IFACE} -j MASQUERADE

[Peer]
PublicKey = ${CLIENT_PUBLIC_KEY}
AllowedIPs = 10.66.66.2/32
EOF
chmod 600 /etc/wireguard/wg0.conf

cat > /etc/sysctl.d/99-azi-vpn.conf <<'EOF'
net.ipv4.ip_forward=1
EOF
sysctl --system >/dev/null

cat > "/root/azi-${CLIENT_LABEL}.conf" <<EOF
[Interface]
PrivateKey = ${CLIENT_PRIVATE_KEY}
Address = 10.66.66.2/32
DNS = 1.1.1.1

[Peer]
PublicKey = ${SERVER_PUBLIC_KEY}
Endpoint = ${SERVER_IPV4}:51820
AllowedIPs = 0.0.0.0/0
PersistentKeepalive = 25
EOF
chmod 600 "/root/azi-${CLIENT_LABEL}.conf"

systemctl enable --now wg-quick@wg0

echo
echo "WireGuard server started."
echo "Allow inbound UDP 51820 in your VPS provider firewall."
echo "Client config saved to /root/azi-${CLIENT_LABEL}.conf"
echo "Transfer that file securely to the Android device; do not commit or paste it into GitHub."
echo "Check status with: wg show"
