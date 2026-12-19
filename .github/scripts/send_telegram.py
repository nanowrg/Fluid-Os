#!/usr/bin/env python3
"""Send a compiled Android APK to a Telegram channel with build metadata.

Supports:
- Telegram Bot API (APKs <= 49 MiB) using TELEGRAM_BOT_TOKEN + TELEGRAM_CHAT_ID
- Telegram MTProto via Telethon (APKs > 49 MiB or FORCE_TG_MTPROTO=true)
  using TG_API_ID + TG_API_HASH + TELEGRAM_BOT_TOKEN + TELEGRAM_CHAT_ID

All credentials are read strictly from environment variables and never logged.
"""

from __future__ import annotations

import asyncio
import hashlib
import json
import os
import re
import subprocess
import sys
import tempfile
from pathlib import Path

MAX_BOT_API_BYTES = 49 * 1024 * 1024  # Safe margin below Telegram Bot API 50 MB limit
TOKEN_RE = re.compile(r"^\d+:[A-Za-z0-9_-]{20,}$")
CHAT_ID_RE = re.compile(r"^(-?\d+|@[A-Za-z0-9_]{5,})$")
API_HASH_RE = re.compile(r"^[0-9a-fA-F]{16,64}$")


def sanitize(text: str, *secrets: str) -> str:
    cleaned = text
    for secret in secrets:
        if secret:
            cleaned = cleaned.replace(secret, "***")
    return cleaned


def sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as fh:
        for chunk in iter(lambda: fh.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def build_caption(
    apk_path: Path,
    apk_size_bytes: int,
    apk_sha256: str,
) -> str:
    app_name = os.environ.get("APP_NAME", "Fluid OS").strip() or "Fluid OS"
    app_id = os.environ.get("APP_ID", "com.aistudio.fluidos.kmpqzx").strip()
    version_name = os.environ.get("APP_VERSION_NAME", "1.0").strip() or "1.0"
    version_code = os.environ.get("APP_VERSION_CODE", "1").strip() or "1"
    branch = os.environ.get("GITHUB_REF_NAME", "main").strip() or "main"
    full_sha = os.environ.get("GITHUB_SHA", "").strip()
    short_sha = full_sha[:7] if full_sha else "unknown"
    run_id = os.environ.get("GITHUB_RUN_ID", "N/A").strip() or "N/A"
    run_number = os.environ.get("GITHUB_RUN_NUMBER", "N/A").strip() or "N/A"
    repo = os.environ.get("GITHUB_REPOSITORY", "").strip()
    server_url = os.environ.get("GITHUB_SERVER_URL", "https://github.com").strip()
    size_mb = apk_size_bytes / (1024 * 1024)

    lines = [
        f"{app_name} — Build #{run_number}",
        f"Paquete: {app_id}",
        f"Versión: {version_name} (code {version_code})",
        f"Rama: {branch}",
        f"Commit Hash: {short_sha}",
        f"Run ID: {run_id}",
        f"Archivo: {apk_path.name} ({size_mb:.2f} MB)",
        f"SHA-256: {apk_sha256}",
    ]
    if repo and run_id != "N/A":
        lines.append(f"Logs: {server_url}/{repo}/actions/runs/{run_id}")

    caption = "\n".join(lines)
    # Telegram captions have a 1024-character limit.
    return caption[:1020]


def send_via_bot_api(
    apk_path: Path,
    caption: str,
    bot_token: str,
    chat_id: str,
) -> None:
    curl_config = f'url = "https://api.telegram.org/bot{bot_token}/sendDocument"\n'
    cmd = [
        "curl",
        "-sS",
        "--max-time",
        "180",
        "-K",
        "-",
        "-F",
        f"chat_id={chat_id}",
        "-F",
        f"caption={caption}",
        "-F",
        f"document=@{apk_path}",
    ]
    proc = subprocess.run(
        cmd,
        input=curl_config,
        text=True,
        capture_output=True,
        check=False,
    )
    if proc.returncode != 0:
        err = sanitize(proc.stderr or proc.stdout, bot_token)
        raise RuntimeError(f"curl falló (código {proc.returncode}): {err.strip()}")

    try:
        payload = json.loads(proc.stdout)
    except json.JSONDecodeError as exc:
        raise RuntimeError(
            f"Respuesta inválida de Telegram: {sanitize(proc.stdout[:300], bot_token)}"
        ) from exc

    if not payload.get("ok"):
        desc = sanitize(str(payload.get("description", "Error desconocido")), bot_token)
        raise RuntimeError(f"Telegram Bot API rechazó el envío: {desc}")

    print("APK enviado correctamente al canal via Telegram Bot API.")


async def _send_via_telethon_async(
    apk_path: Path,
    caption: str,
    bot_token: str,
    chat_id: str,
    api_id: int,
    api_hash: str,
) -> None:
    from telethon import TelegramClient  # type: ignore

    target: int | str = int(chat_id) if re.match(r"^-?\d+$", chat_id) else chat_id
    with tempfile.TemporaryDirectory() as tmp_dir:
        session_path = os.path.join(tmp_dir, "fluid_ci_bot")
        client = TelegramClient(session_path, api_id, api_hash)
        try:
            await client.start(bot_token=bot_token)
            await client.send_file(
                target,
                file=str(apk_path),
                caption=caption,
                force_document=True,
            )
        finally:
            await client.disconnect()


def send_via_mtproto(
    apk_path: Path,
    caption: str,
    bot_token: str,
    chat_id: str,
    api_id_raw: str,
    api_hash: str,
) -> None:
    try:
        api_id = int(api_id_raw)
    except ValueError as exc:
        raise RuntimeError("TG_API_ID debe ser un número entero.") from exc
    if not API_HASH_RE.match(api_hash):
        raise RuntimeError("TG_API_HASH no tiene un formato hexadecimal válido.")

    try:
        asyncio.run(
            _send_via_telethon_async(
                apk_path=apk_path,
                caption=caption,
                bot_token=bot_token,
                chat_id=chat_id,
                api_id=api_id,
                api_hash=api_hash,
            )
        )
    except Exception as exc:
        raise RuntimeError(
            f"Error enviando por MTProto/Telethon: {sanitize(str(exc), bot_token, api_hash)}"
        ) from exc

    print("APK enviado correctamente al canal via Telegram MTProto (Telethon).")


def main() -> int:
    apk_path_str = os.environ.get("APK_PATH", "").strip()
    if not apk_path_str:
        print("::error::APK_PATH no está definido.")
        return 1

    apk_path = Path(apk_path_str)
    if not apk_path.is_file():
        print(f"::error::No se encontró el APK en: {apk_path}")
        return 1

    bot_token = os.environ.get("TELEGRAM_BOT_TOKEN", "").strip()
    chat_id = os.environ.get("TELEGRAM_CHAT_ID", "").strip()
    api_id_raw = os.environ.get("TG_API_ID", "").strip()
    api_hash = os.environ.get("TG_API_HASH", "").strip()
    force_mtproto = os.environ.get("FORCE_TG_MTPROTO", "").strip().lower() == "true"

    if not bot_token or not chat_id:
        print(
            "::warning::Envío a Telegram omitido: faltan TELEGRAM_BOT_TOKEN y/o TELEGRAM_CHAT_ID en GitHub Secrets."
        )
        return 0

    if not TOKEN_RE.match(bot_token):
        print("::error::TELEGRAM_BOT_TOKEN no tiene un formato válido de BotFather.")
        return 1

    if not CHAT_ID_RE.match(chat_id):
        print(
            "::error::TELEGRAM_CHAT_ID debe ser un ID numérico (ej. -1001234567890) o @usuario."
        )
        return 1

    apk_size = apk_path.stat().st_size
    apk_sha256 = os.environ.get("APK_SHA256", "").strip() or sha256_file(apk_path)
    caption = build_caption(apk_path, apk_size, apk_sha256)

    use_mtproto = force_mtproto or apk_size > MAX_BOT_API_BYTES
    if use_mtproto:
        if not api_id_raw or not api_hash:
            print(
                "::warning::El APK supera 49 MB (o FORCE_TG_MTPROTO=true), pero faltan TG_API_ID y/o TG_API_HASH en GitHub Secrets. Descárgalo desde Artifacts."
            )
            return 0
        try:
            send_via_mtproto(apk_path, caption, bot_token, chat_id, api_id_raw, api_hash)
        except Exception as exc:
            print(f"::error::{sanitize(str(exc), bot_token, api_hash)}")
            return 1
    else:
        try:
            send_via_bot_api(apk_path, caption, bot_token, chat_id)
        except Exception as exc:
            print(f"::error::{sanitize(str(exc), bot_token, api_hash)}")
            return 1

    return 0


if __name__ == "__main__":
    sys.exit(main())
