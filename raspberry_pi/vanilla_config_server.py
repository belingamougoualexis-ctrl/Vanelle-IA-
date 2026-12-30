#!/usr/bin/env python3
"""Small authenticated configuration endpoint for the Vanilla glasses Pi runtime.

Run on the Raspberry Pi:
  export VANILLA_PAIRING_TOKEN="$(python3 -c 'import secrets; print(secrets.token_urlsafe(32))')"
  python3 vanilla_config_server.py --host 0.0.0.0 --port 8765

The token must match the value entered in the Android companion app.
"""
from __future__ import annotations

import argparse
import hmac
import json
import os
import tempfile
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from typing import Any

CONFIG_PATH = Path(os.environ.get("VANILLA_CONFIG_PATH", str(Path.home() / ".config" / "vanilla-glasses" / "config.json")))
MAX_BODY = 16 * 1024
ALLOWED_LANGUAGES = {
    "Français", "English", "Español", "Deutsch", "العربية",
    "Português", "中文", "日本語",
}
BOOLEAN_FIELDS = {
    "assistant_enabled",
    "voice_control_enabled",
    "spoken_responses_enabled",
    "translation_enabled",
}


def validate_config(payload: Any) -> dict[str, Any]:
    if not isinstance(payload, dict):
        raise ValueError("Le corps JSON doit être un objet.")
    if payload.get("schema_version") != 1:
        raise ValueError("Version de configuration non prise en charge.")
    result: dict[str, Any] = {"schema_version": 1}
    for field in BOOLEAN_FIELDS:
        value = payload.get(field)
        if not isinstance(value, bool):
            raise ValueError(f"Paramètre booléen invalide : {field}.")
        result[field] = value
    language = payload.get("preferred_language")
    if language not in ALLOWED_LANGUAGES:
        raise ValueError("Langue non prise en charge.")
    result["preferred_language"] = language
    result["updated_by"] = "vanilla-android-companion"
    return result


def save_atomically(config: dict[str, Any]) -> None:
    CONFIG_PATH.parent.mkdir(parents=True, exist_ok=True)
    fd, temporary_name = tempfile.mkstemp(
        prefix="config-", suffix=".tmp", dir=str(CONFIG_PATH.parent)
    )
    try:
        with os.fdopen(fd, "w", encoding="utf-8") as output:
            json.dump(config, output, ensure_ascii=False, indent=2)
            output.write("\n")
            output.flush()
            os.fsync(output.fileno())
        os.chmod(temporary_name, 0o600)
        os.replace(temporary_name, CONFIG_PATH)
    finally:
        try:
            os.unlink(temporary_name)
        except FileNotFoundError:
            pass


class Handler(BaseHTTPRequestHandler):
    server_version = "VanillaPiConfig/1.0"

    def do_POST(self) -> None:  # noqa: N802
        if self.path != "/api/v1/config":
            self._reply(404, {"applied": False, "message": "Endpoint inconnu."})
            return

        expected = os.environ.get("VANILLA_PAIRING_TOKEN", "")
        supplied = self.headers.get("Authorization", "")
        if len(expected) < 16 or not hmac.compare_digest(
            supplied, "Bearer " + expected
        ):
            self._reply(401, {"applied": False, "message": "Authentification refusée."})
            return

        try:
            length = int(self.headers.get("Content-Length", "0"))
            if length <= 0 or length > MAX_BODY:
                raise ValueError("Taille de requête invalide.")
            raw = self.rfile.read(length)
            payload = json.loads(raw.decode("utf-8"))
            config = validate_config(payload)
            save_atomically(config)
        except (ValueError, UnicodeDecodeError, json.JSONDecodeError) as error:
            self._reply(400, {"applied": False, "message": str(error)})
            return
        except OSError:
            self._reply(500, {"applied": False, "message": "Écriture de configuration impossible."})
            return

        self._reply(200, {"applied": True, "message": "Réglages enregistrés sur le Raspberry Pi."})

    def log_message(self, format: str, *args: object) -> None:
        # Do not log request headers or pairing tokens.
        print("VanillaPiConfig:", format % args)

    def _reply(self, status: int, body: dict[str, Any]) -> None:
        encoded = json.dumps(body, ensure_ascii=False).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(encoded)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(encoded)


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--host", default="127.0.0.1")
    parser.add_argument("--port", type=int, default=8765)
    args = parser.parse_args()
    if not os.environ.get("VANILLA_PAIRING_TOKEN") or len(
        os.environ["VANILLA_PAIRING_TOKEN"]
    ) < 16:
        raise SystemExit("Définissez VANILLA_PAIRING_TOKEN (16 caractères minimum).")
    server = ThreadingHTTPServer((args.host, args.port), Handler)
    print(f"Vanilla Pi config service listening on {args.host}:{args.port}")
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        server.server_close()


if __name__ == "__main__":
    main()
