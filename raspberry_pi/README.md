# Raspberry Pi 5 — Vanilla configuration service

This service receives Android companion settings over the local Wi-Fi network. It does not yet run the voice assistant, camera, translation or vision runtime; those are separate glasses-side services.

## Install

On Raspberry Pi OS:

```bash
sudo mkdir -p /opt/vanilla-glasses
sudo cp raspberry_pi/vanilla_config_server.py /opt/vanilla-glasses/
sudo chmod 755 /opt/vanilla-glasses/vanilla_config_server.py
sudo install -m 644 raspberry_pi/vanilla-config.service /etc/systemd/system/vanilla-config.service
sudo sh -c 'umask 077; printf "VANILLA_PAIRING_TOKEN=%s\\n" "$(python3 -c "import secrets; print(secrets.token_urlsafe(32))")" > /etc/vanilla-glasses.env'
sudo systemctl daemon-reload
sudo systemctl enable --now vanilla-config.service
sudo systemctl status vanilla-config.service
```

The service runs as the default Raspberry Pi OS user `pi`. If your installation uses another username, change `User`, `Group`, and `ReadWritePaths` in the systemd unit before enabling it.

Find the Pi's private Wi-Fi address with `hostname -I`. In Android Settings, enter:

- Raspberry Pi address: `http://<PI_PRIVATE_IP>:8765`
- Pairing token: `sudo cat /etc/vanilla-glasses.env` (copy only the value after the equals sign)

The token file is root-readable only. Keep the token private and do not expose port 8765 to the public internet. For access beyond a trusted local network, place the service behind HTTPS with certificate validation and a firewall.

## Verify

```bash
sudo journalctl -u vanilla-config.service -f
sudo cat /var/lib/vanilla-glasses/config.json
```

Android displays success only after the service has authenticated the request, validated the complete settings object, written it atomically, and returned `applied: true`.

## Scope

This service implements configuration receipt only. It is not a BLE GATT server and does not claim that camera, microphone, assistant, translation or battery telemetry are already working. Those features require the Raspberry Pi runtime and hardware drivers.
