# Personal production deployment (Webacte)

Guide for a private Plainphone instance based on the project's own Compose,
backup and DNS docs. Fill secrets locally; never commit `.env`.

## What this folder provides

| File | Role |
|---|---|
| `Caddyfile.example` | HTTPS reverse proxy (Let's Encrypt) in front of the app |
| `compose.override.example.yaml` | Optional Compose extras (Caddy, bind ports, backup hints) |
| `.env.production.example` | Production-oriented env template derived from `.env.example` |
| `UPDATE.md` | How to pull upstream Plainphone and redeploy |
| `../redmi-note-11-lab.md` | Lab notes for Strong/Light on a Redmi Note 11 (no wipe until approved) |

Official references: [docs/self-hosting.md](../../docs/self-hosting.md),
[docs/self-hosting-dns.md](../../docs/self-hosting-dns.md),
[docs/operations.md](../../docs/operations.md),
[docs/push-setup.md](../../docs/push-setup.md).

## Checklist before go-live

1. DNS A/AAAA for `app.example.org` (and optional `dns.example.org`) → your server.
2. Copy `.env.production.example` → `/etc/plainphone/.env` (mode 0600); set strong `POSTGRES_PASSWORD`, `PUBLIC_URL=https://…`, mail, `TRUST_PROXY=true`.
3. Generate VAPID keys if you want web push; configure FCM/APNs/ntfy per push-setup.
4. Prefer `DNS_PROVIDER=http` with the `dns/` stack for real filters; `mock` only for dry runs.
5. Put Caddy (or Traefik) in front; do **not** publish 8080 publicly.
6. Schedule encrypted backups (`deploy/backup.Dockerfile` + systemd units in operations.md).
7. `docker compose --env-file /etc/plainphone/.env up -d --build`
8. `curl -fsS https://app.example.org/api/health` → `ok: true`, `compatibility: 1`.

## Auth and abuse controls

- Magic-link mail only (no passwords). Harden SMTP (SPF/DKIM/DMARC).
- Turn on `BOT_CHALLENGE=altcha` once parent apps support it; keep `SPAM_HONEYPOT=on`, `BLOCK_DISPOSABLE_EMAIL=on`.
- Set `SIGNUP_DAILY_CAP` / `HOUSEHOLD_PHONE_CAP` if the instance is exposed beyond your family.
- Optional Google OAuth only for Factory Reset Protection (`GOOGLE_OAUTH_*`).

## Location and notifications

- Location (“Find”) works once the phone is paired and location sharing is enabled in rules; no extra server secret beyond a working API/HTTPS.
- Remote notifications: configure at least one of web push (VAPID), FCM, APNs, or UnifiedPush/ntfy (`deploy/ntfy-compose.yaml`).

## Secrets

Store `/etc/plainphone/.env`, age backup identities, SMTP and push credentials outside git.
Rotate `POSTGRES_PASSWORD` and mail credentials with a documented procedure before first production use.
