# Lab: Redmi Note 11 NFC (2201117TY) + local Plainphone

HyperOS · Android 13 · **no factory reset / no OEM unlock without explicit approval.**

## Prerequisites

- PC: Node 24, JDK 21, Android SDK (`platforms;android-37.0`, `build-tools;36.1.0`), `adb`
- Docker Postgres for API (this lab used host port **5434** when 5432 was busy)
- Same Wi-Fi as the phone; router client isolation off
- Debug APK (with French `values-fr`): `android/app/build/outputs/apk/github/debug/app-github-debug.apk` (cleartext HTTP allowed)
- Rebuild after translation changes: `cd android && gradlew :app:assembleGithubDebug`

## Useful ADB (non-destructive)

```bat
adb devices
adb install -r android\app\build\outputs\apk\github\debug\app-github-debug.apk
adb shell getprop ro.product.model
adb shell getprop ro.build.version.release
adb logcat -s Plainphone:*
```

Do **not** run `dpm set-device-owner` unless the device is freshly reset and you approve Strong lab setup.

## Light mode first (recommended)

1. API: `DATABASE_URL=postgres://postgres:dev@localhost:5434/postgres MAIL_PROVIDER=log pnpm dev:server`
2. Web: `pnpm dev:web` — open `http://<PC-LAN-IP>:5173` from the phone or PC
3. Sign in (magic link appears in server log)
4. Add phone → already in use → Child → open setup link on the Redmi Chrome
5. Install debug APK; complete permissions; Xiaomi: Autostart + unrestricted battery for Plainphone
6. Confirm pair, sync, language `fr` when available

## Strong mode (later, destructive)

Requires factory reset + welcome-screen 6-tap QR. Provisioning `--server-url` **must be HTTPS**.
Use a tunnel (Cloudflare/ngrok) or LAN TLS reverse proxy; set `PUBLIC_URL` accordingly.
See `docs/setup-test-phone.md` and Xiaomi rows in `docs/bypass-checklist.md` (X1–X4, Dual apps, Second space).

## Functional / security test matrix (after enroll)

| Area | Checks |
|---|---|
| Calls/SMS | Default roles, approved vs unknown, 112 |
| Quotas | School/bedtime, app limits, more time |
| GPS | Find + child-visible request |
| Amazon Music | Allow / limit / block |
| Pronote | Allow package or filter domains |
| Bypass | A/R/U/D/N/X/M subset; report real bypasses privately |

## Human gates

- Approve Light install on the daily driver vs spare only
- Approve any factory reset for Strong
- Choose HTTPS exposure for Strong QR
