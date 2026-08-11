#!/usr/bin/env python3
"""Generate a signed, versioned TeethTech client Docker delivery."""

from __future__ import annotations

import argparse
import base64
import datetime as dt
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tempfile
import unicodedata
import uuid


PROJECT_DIR = Path(__file__).resolve().parent.parent
COMPOSE_FILES = (
    "docker-compose.yml",
    "docker-compose.prod.yml",
    "docker-compose.frontend.yml",
)


def parser() -> argparse.ArgumentParser:
    result = argparse.ArgumentParser(
        description="Sign a license and create an isolated Docker package for one client."
    )
    result.add_argument("--client", help="Client name; defaults to clientName in rsa/license.json")
    result.add_argument(
        "--expires-at",
        help="Deadline as YYYY-MM-DD or YYYY-MM-DDTHH:MM:SS; defaults to expiresAt in license.json",
    )
    result.add_argument(
        "--fingerprint",
        help="Windows MachineGuid/server fingerprint; defaults to serverFingerprint in license.json",
    )
    result.add_argument(
        "--windows-machine-guid",
        help="Alias for --fingerprint when licensing a Windows Docker Desktop host",
    )
    result.add_argument("--rsa-dir", type=Path, help="Directory containing private.pem, public.pem and license.json")
    result.add_argument(
        "--output-dir",
        type=Path,
        default=PROJECT_DIR / "license-deliveries",
        help="Delivery root (default: project/license-deliveries)",
    )
    result.add_argument("--backend-image", default="erkebulanzh/teeth-tech-crm:latest")
    result.add_argument("--cors-origins", default="http://localhost,http://localhost:3000")
    result.add_argument(
        "--env-file",
        type=Path,
        default=PROJECT_DIR / ".env",
        help="Existing deployment .env to copy (default: project/.env)",
    )
    return result


def discover_rsa_dir(explicit: Path | None) -> Path:
    if explicit:
        return explicit.expanduser().resolve()
    env_dir = os.environ.get("TEETHTECH_RSA_DIR")
    if env_dir:
        return Path(env_dir).expanduser().resolve()
    candidates = [Path.cwd(), *(parent / "rsa" for parent in PROJECT_DIR.parents)]
    for candidate in candidates:
        if (candidate / "private.pem").is_file() and (candidate / "public.pem").is_file():
            return candidate.resolve()
    raise ValueError("RSA directory not found; pass --rsa-dir or set TEETHTECH_RSA_DIR")


def required_file(directory: Path, name: str) -> Path:
    path = directory / name
    if not path.is_file():
        raise ValueError(f"Required file is missing: {path}")
    return path


def normalize_deadline(value: str) -> str:
    try:
        if re.fullmatch(r"\d{4}-\d{2}-\d{2}", value):
            parsed = dt.datetime.combine(dt.date.fromisoformat(value), dt.time(23, 59, 59))
        else:
            parsed = dt.datetime.fromisoformat(value)
    except ValueError as exc:
        raise ValueError("expiresAt must be YYYY-MM-DD or ISO local datetime") from exc
    if parsed.tzinfo is not None:
        raise ValueError("expiresAt must not contain a timezone because the backend uses LocalDateTime")
    if parsed <= dt.datetime.now():
        raise ValueError(f"License deadline is not in the future: {parsed.isoformat()}")
    return parsed.replace(microsecond=0).isoformat()


def safe_slug(client: str) -> str:
    normalized = unicodedata.normalize("NFKD", client).encode("ascii", "ignore").decode("ascii")
    slug = re.sub(r"[^a-zA-Z0-9]+", "-", normalized).strip("-").lower()
    if not slug:
        slug = "client-" + hashlib.sha256(client.encode("utf-8")).hexdigest()[:10]
    return slug[:80]


def normalize_fingerprint(value: str, windows_machine_guid: bool) -> str:
    normalized = value.strip().lower()
    if normalized == "any":
        return normalized
    if windows_machine_guid:
        try:
            return str(uuid.UUID(normalized))
        except ValueError as exc:
            raise ValueError(
                "Windows MachineGuid must be an exact UUID without brackets or extra characters, "
                "for example 8a47dc43-52a0-46b7-b26f-cc686ea4cd62"
            ) from exc
    if any(char in normalized for char in "\r\n"):
        raise ValueError("A server fingerprint must be a single line")
    return normalized


def run_openssl(arguments: list[str]) -> None:
    process = subprocess.run(arguments, capture_output=True, text=True, check=False)
    if process.returncode != 0:
        detail = process.stderr.strip() or process.stdout.strip() or "unknown OpenSSL error"
        raise RuntimeError(detail)


def docker_compose_for_delivery(source: Path) -> str:
    content = source.read_text(encoding="utf-8")
    if source.name == "docker-compose.yml":
        content = content.replace(
            "    build:\n      context: .\n      dockerfile: Dockerfile\n"
            "    image: ${BACKEND_IMAGE:-teethtech-crm:local}\n",
            "    image: ${BACKEND_IMAGE:-erkebulanzh/teeth-tech-crm:latest}\n"
            "    pull_policy: always\n",
        )
    return content


def parse_env(content: str) -> dict[str, str]:
    values: dict[str, str] = {}
    for line in content.splitlines():
        if line and not line.lstrip().startswith("#") and "=" in line:
            key, value = line.split("=", 1)
            values[key.strip()] = value
    return values


def valid_jwt_secret(value: str | None) -> bool:
    if not value:
        return False
    try:
        return len(base64.b64decode(value, validate=True)) >= 32
    except (ValueError, base64.binascii.Error):
        return False


def write_env(path: Path, args: argparse.Namespace) -> None:
    source = args.env_file.expanduser().resolve()
    if not source.is_file():
        raise ValueError(f"Deployment env file is missing: {source}")
    content = source.read_text(encoding="utf-8")
    source_values = parse_env(content)
    required = (
        "POSTGRES_PASSWORD", "REDIS_PASSWORD", "MINIO_ROOT_USER", "MINIO_ROOT_PASSWORD",
        "JWT_SECRET", "INTEGRATION_API_KEY", "APP_CORS_ALLOWED_ORIGINS",
    )
    missing = [key for key in required if not source_values.get(key)]
    if missing:
        raise ValueError(f"Deployment env is missing required values: {', '.join(missing)}")
    if not valid_jwt_secret(source_values.get("JWT_SECRET")):
        raise ValueError("JWT_SECRET in deployment env must be standard Base64 containing at least 32 bytes")

    overrides = {
        "BACKEND_IMAGE": args.backend_image,
        "LICENSE_ENABLED": "true",
        "LICENSE_SIGNATURE_PATH": "/app/config/license.lic",
        "LICENSE_DATA_PATH": "/app/config/license.json",
        "LICENSE_PUBLIC_KEY_PATH": "/app/config/public.pem",
    }
    lines = content.splitlines()
    replaced: set[str] = set()
    for index, line in enumerate(lines):
        if not line.lstrip().startswith("#") and "=" in line:
            key = line.split("=", 1)[0].strip()
            if key in overrides:
                lines[index] = f"{key}={overrides[key]}"
                replaced.add(key)
    if lines and lines[-1]:
        lines.append("")
    lines.append("# License delivery settings (added by generator)")
    lines.extend(f"{key}={value}" for key, value in overrides.items() if key not in replaced)
    path.write_text("\n".join(lines) + "\n", encoding="utf-8")
    path.chmod(0o600)


def write_windows_launcher(path: Path, project_name: str) -> None:
    script = f'''param(
    [ValidateSet("start", "stop", "status", "logs", "update")]
    [string]$Action = "start"
)
$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

$actual = (Get-ItemPropertyValue -Path "HKLM:\\SOFTWARE\\Microsoft\\Cryptography" -Name "MachineGuid").ToString().Trim().ToLowerInvariant()
$license = Get-Content -Raw ".\\config\\license.json" | ConvertFrom-Json
$expected = $license.serverFingerprint.ToString().Trim().ToLowerInvariant()

Write-Host "License client: $($license.clientName)"
Write-Host "License expires: $($license.expiresAt)"
Write-Host "Expected MachineGuid: $expected"
Write-Host "Current MachineGuid:  $actual"

if ($expected -ne "any" -and $actual -ne $expected) {{
    throw "This license belongs to another Windows computer. Expected $expected, current $actual"
}}

$env:SERVER_FINGERPRINT = $actual
$compose = @("compose", "-p", "{project_name}", "-f", "docker-compose.prod.yml")
switch ($Action) {{
    "start"  {{ & docker @compose "up" "-d" }}
    "stop"   {{ & docker @compose "down" }}
    "status" {{ & docker @compose "ps" "-a" }}
    "logs"   {{ & docker @compose "logs" "--tail=300" "backend-app" }}
    "update" {{ & docker @compose "pull" "backend-app"; if ($LASTEXITCODE -eq 0) {{ & docker @compose "up" "-d" "backend-app" }} }}
}}
if ($LASTEXITCODE -ne 0) {{ throw "Docker Compose failed with exit code $LASTEXITCODE" }}
'''
    path.write_text(script, encoding="utf-8-sig")


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(65536), b""):
            digest.update(chunk)
    return digest.hexdigest()


def build_manifest(package: Path) -> None:
    files = sorted(path for path in package.rglob("*") if path.is_file() and path.name != "MANIFEST.sha256")
    lines = [f"{sha256(path)}  {path.relative_to(package).as_posix()}\n" for path in files]
    (package / "MANIFEST.sha256").write_text("".join(lines), encoding="utf-8")


def main() -> int:
    args = parser().parse_args()
    try:
        rsa_dir = discover_rsa_dir(args.rsa_dir)
        private_key = required_file(rsa_dir, "private.pem")
        public_key = required_file(rsa_dir, "public.pem")
        template_path = required_file(rsa_dir, "license.json")
        template = json.loads(template_path.read_text(encoding="utf-8"))

        client = (args.client or template.get("clientName") or "").strip()
        expires_at = args.expires_at or template.get("expiresAt") or ""
        if args.fingerprint and args.windows_machine_guid:
            raise ValueError("Use either --fingerprint or --windows-machine-guid, not both")
        raw_fingerprint = (
            args.windows_machine_guid or args.fingerprint or template.get("serverFingerprint") or ""
        )
        fingerprint = normalize_fingerprint(
            str(raw_fingerprint),
            args.windows_machine_guid is not None
            or (not args.fingerprint and template.get("fingerprintType") == "WINDOWS_MACHINE_GUID"),
        )
        if not client or any(char in client for char in "\r\n"):
            raise ValueError("A non-empty single-line client name is required")
        if not expires_at:
            raise ValueError("License deadline is required")
        if not fingerprint:
            raise ValueError("A server fingerprint or ANY is required")

        normalized_deadline = normalize_deadline(expires_at)
        now = dt.datetime.now()
        run_id = now.strftime("%Y%m%d-%H%M%S-%f")
        slug = safe_slug(client)
        output_root = args.output_dir.expanduser().resolve()
        client_root = output_root / "clients" / slug
        final_package = client_root / run_id
        log_dir = output_root / "logs" / now.strftime("%Y-%m-%d") / slug
        log_dir.mkdir(parents=True, exist_ok=True)
        log_path = log_dir / f"{run_id}.log"

        with tempfile.TemporaryDirectory(prefix=f".{slug}-", dir=output_root if output_root.exists() else None) as temp:
            staging = Path(temp) / run_id
            config = staging / "config"
            config.mkdir(parents=True)
            license_data = {
                "clientName": client,
                "expiresAt": normalized_deadline,
                "serverFingerprint": fingerprint,
                "fingerprintType": "WINDOWS_MACHINE_GUID" if fingerprint.lower() != "any" else "ANY",
            }
            json_path = config / "license.json"
            signature_path = config / "license.lic"
            generated_public_key = config / "public.pem"
            json_path.write_text(json.dumps(license_data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
            shutil.copy2(public_key, generated_public_key)

            run_openssl([
                "openssl", "dgst", "-sha256", "-sign", str(private_key),
                "-out", str(signature_path), str(json_path),
            ])
            run_openssl([
                "openssl", "dgst", "-sha256", "-verify", str(generated_public_key),
                "-signature", str(signature_path), str(json_path),
            ])

            for compose_name in COMPOSE_FILES:
                source = required_file(PROJECT_DIR, compose_name)
                (staging / compose_name).write_text(docker_compose_for_delivery(source), encoding="utf-8")
            write_env(staging / ".env", args)
            write_windows_launcher(staging / "start-windows.ps1", slug)
            (staging / "README.txt").write_text(
                "TeethTech client delivery\n"
                f"Client: {client}\nExpires at: {normalized_deadline}\n"
                f"Fingerprint: {fingerprint}\n\n"
                "Windows start:\n  powershell -ExecutionPolicy Bypass -File .\\start-windows.ps1 start\n"
                "Check:\n  powershell -ExecutionPolicy Bypass -File .\\start-windows.ps1 status\n"
                "Logs:\n  powershell -ExecutionPolicy Bypass -File .\\start-windows.ps1 logs\n"
                "Never place private.pem in this directory.\n",
                encoding="utf-8",
            )
            build_manifest(staging)
            client_root.mkdir(parents=True, exist_ok=True)
            shutil.move(str(staging), final_package)

        log_lines = [
            f"timestamp={now.isoformat(timespec='seconds')}",
            f"client={client}",
            f"client_slug={slug}",
            f"expires_at={normalized_deadline}",
            f"server_fingerprint={fingerprint}",
            f"rsa_dir={rsa_dir}",
            f"package={final_package}",
            "signature_verification=OK",
            "private_key_copied=false",
            f"deployment_env_source={args.env_file.expanduser().resolve()}",
        ]
        log_path.write_text("\n".join(log_lines) + "\n", encoding="utf-8")
        log_path.chmod(0o600)
        print(f"License signature verified: OK")
        print(f"Client package: {final_package}")
        print(f"Audit log: {log_path}")
        return 0
    except (OSError, ValueError, RuntimeError, json.JSONDecodeError) as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
