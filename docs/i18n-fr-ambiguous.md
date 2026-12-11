# Ambiguous or high-care French strings

Strings that need a human decision, not a mechanical translation. Address: parents *vous*, child *tu*.

## Product / legal tone

| Area | Why careful |
|---|---|
| Privacy policy, terms, account deletion (`site/content`) | Legal meaning; keep aligned with EN/DA |
| `login.testService`, `login.terms`, `nav.terms` | Alpha test-service wording |
| `packages/i18n` anti-abuse / signup-cap | Security check, throwaway addresses, invitation caps |
| Pricing / “always free” promises on the site | Must match English and Danish pricing promise |

## Safety and emergency

| Area | Why careful |
|---|---|
| SOS titles/bodies (server push + Android `sos_*`) | Short limits (often ≤30 chars on pushes); calm, clear |
| `sos_sms_*` fallback SMS | Built on the phone when the server is unreachable |
| Helplines / Help | Child *tu*; never block or shame |
| “Call 112” / emergency dialer | Keep national emergency number conventions |
| Code-word / hidden SOS | Must stay discreet in wording |

## Child vs parent voice

| Surface | Address |
|---|---|
| Dashboard, parent app, mails, pushes | *vous* |
| Android home, stop screen, SOS (child), shield (`ShieldCopy`) | *tu* |
| “What can my parents see?” | *tu* |
| Setup QR / Add phone (parent holds the phone) | *vous* |
| Myself / Self profile | *vous* (adult about themselves) |

## Terms with several good French options

| English | Candidates | Lean |
|---|---|---|
| Household | foyer / famille / ménage | **foyer** |
| Approvals | validations / demandes / approbations | **validations** (nav) |
| Release the phone | libérer / retirer Plainphone | **libérer le téléphone** |
| Lift the lock | lever le verrouillage / assouplir | **lever le verrouillage** |
| Key (Myself) | clé / code / validation | **clé** |
| More time | plus de temps / du temps en plus | **plus de temps** |
| Bedtime | coucher / heure du coucher / nuit | **coucher** (short labels); full phrase when needed |
| School time | temps scolaire / heures d’école | **temps scolaire** |
| Find | localiser / trouver | **Localiser** (button) |
| Locked | verrouillé / protégé | status: **Verrouillé** if matching EN Locked |

## Apple Settings names (iPhone / platform.ts)

Use Apple’s French Settings labels, not invented ones:

- Temps d’écran, Temps d’arrêt, Limites de communication, Partage familial, Contacts uniquement

## Android plurals

`values-fr` must define correct `quantity` forms (`one` / `other`; French rarely needs `many`). Check every `<plurals>` against English names via `scripts/check-i18n-locale.mjs`.

## Placeholders

Never reorder or rename `{name}`, `{email}`, `{when}`, `{app}`, `{minutes}`, etc. The checker enforces name parity with English.
