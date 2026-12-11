# Updating a personal instance from upstream

Upstream: `https://github.com/plainphone/plainphone`  
Your fork may track translation work on `feat/french-translation`.

## Routine update

```sh
cd /opt/plainphone   # or your deploy checkout
git fetch upstream
git checkout main
git merge --ff-only upstream/main   # or rebase; resolve conflicts
# Review CHANGELOG / release notes and docs/self-hosting.md
cp .env.example /tmp/env.example.diff-base
# Diff new variables into /etc/plainphone/.env manually
docker compose --env-file /etc/plainphone/.env build app
docker compose --env-file /etc/plainphone/.env up -d
curl -fsS "$PUBLIC_URL/api/health"
```

Migrations run at start when `MIGRATE_ON_START=true`.

## After a French translation merge

1. Rebuild the phone APK (`assembleGithubRelease` or your signing flow).
2. Publish APK over HTTPS; set `APK_DOWNLOAD_URL` / checksum if Strong QR should install your build.
3. Rebuild parent-app / site if you serve them from this host.
4. Smoke-test language picker (`fr`) on dashboard and one phone.

## Rollback

Keep the previous Compose image tag or `docker compose` project history.
Restore Postgres from the encrypted age backup (operations.md) if a migration misbehaves.
Never wipe phones to roll back the server.
