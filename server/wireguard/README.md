# AZi VPN WireGuard Gateway

This folder is the standalone gateway deployment for the AZi VPN project. It is separate from AZi Wish, the messenger, and other application repositories.

## Requirements

- A Linux VPS or dedicated server that you own or are authorized to administer.
- A hosting provider that permits VPN traffic and provides a public IPv4 address.
- An upstream internet connection and permission to route traffic through that server.
- Docker Engine and the Docker Compose plugin.
- UDP port 51820 allowed by the provider firewall and the host firewall.

A VPN gateway does not create internet access. It routes a client's traffic through the server's existing upstream connection.

## Configure

1. Copy `.env.example` to `.env`.
2. Set `SERVERURL` to the server's public IP or DNS name.
3. Review the peer count, DNS, and allowed routes.
4. Start the service with `docker compose up -d`.
5. Inspect logs with `docker compose logs --tail=100 wireguard`.
6. Retrieve the generated client profile from the server's private `config` directory and import it into the AZi VPN Android client.

Do not upload `.env`, generated peer configurations, private keys, or server credentials to GitHub. Keep the generated `config` directory private and backed up securely.

## Security and production gates

- Use a supported, patched Linux host and keep Docker images updated deliberately.
- Restrict SSH access and enable host firewall rules.
- Confirm forwarding and NAT are correctly configured by the hosting provider or administrator.
- Do not expose a management UI to the public internet.
- Monitor gateway capacity, abuse reports, uptime, and data usage.
- Publish clear privacy, retention, acceptable-use, and support policies before inviting users.
- Do not advertise unlimited service until upstream bandwidth and fair-use terms can support it.

## Current status

This is deployable infrastructure configuration, not a live AZi VPN service. No server, public endpoint, user accounts, paid plans, or internet capacity are provisioned by this repository. Deployment requires an authorized server and its administrator.
