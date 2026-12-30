# Raspberry Pi transport protocol — JARVIS GLASSES

## Roles
- Android is a configuration companion only. It does not capture from the phone camera or microphone.
- Raspberry Pi 5 owns the glasses camera, microphone, wake-word detection, speech recognition, assistant, translation and spoken responses.
- Bluetooth is the preferred nearby control/audio path once the exact BLE GATT profile is implemented by the Pi runtime.
- Wi-Fi carries configuration and larger data transfers.

## Wi-Fi configuration endpoint
Android sends an authenticated HTTPS request (or HTTP only to a private LAN host):

- Method: POST
- Path: /api/v1/config
- Header: Content-Type: application/json
- Header: Authorization: Bearer <pairing-token>

Version 1 payload:
```json
{
  "schema_version": 1,
  "assistant_enabled": true,
  "voice_control_enabled": true,
  "spoken_responses_enabled": true,
  "translation_enabled": true,
  "preferred_language": "Français",
  "transport": "wifi",
  "source": "vanilla-android-companion"
}
```

The Pi must validate the token, schema version and values, apply the settings, then respond with HTTP 2xx and:
```json
{"applied": true, "message": "Configuration appliquée"}
```

The Android app shows success only when it receives this explicit acknowledgement. A timeout, HTTP error, invalid JSON or applied=false is a failure. The pairing token is not persisted by Android.

## BLE GATT — implementation gate
Do not guess service or characteristic UUIDs. Before enabling BLE data transfer, implement and document:
- authenticated pairing/bonding and a stable service UUID;
- configuration write characteristic (write-with-response);
- status/telemetry notify characteristic;
- command/result characteristic with request IDs and acknowledgements;
- version negotiation, payload limits, timeout/retry rules and error codes.

Until the Raspberry Pi daemon and its GATT profile exist, Android Bluetooth pairing is only OS-level pairing/audio and is not represented as a data-sync channel.

## Privacy and safety
- Keep wake-word detection and ambient listening on-device.
- Do not upload continuous ambient audio.
- Require explicit confirmation for sensitive actions.
- Never fabricate camera, battery, microphone, connection or command status.
- Prefer HTTPS; plain HTTP is limited in app code to private LAN IP addresses or .local hostnames.
