<!--
  Working glossary for the French contribution (feat/french-translation).
  Not part of the product UI. Keep in sync while translating; can move into
  docs/translations.md when the PR lands, if maintainers want it.
-->

# French glossary (Plainphone)

Conventions:

- Calm, plain French. No judgment, streaks or rewards.
- No em dashes (`—`). Prefer periods or commas.
- **Parents / dashboard / setup / mails / pushes: *vous*.**
- **Child phone UI / shield / blocked screens: *tu*.**
- Prefer the same term everywhere once chosen. Prefer Danish/English meaning over literal German calques when they diverge.

## Core product terms

| English | French | Notes |
|---|---|---|
| Plainphone | Plainphone | Brand name, never translated |
| phone | téléphone | Device; not “portable” in UI |
| household | foyer | Prefer *foyer* over *ménage* (calmer, family sense) |
| parent / parents | parent / parents | Inclusive; avoid *tuteur* unless legal text |
| child | enfant | Child profile |
| Myself / Self | Moi-même | Profile for adults locking their own phone |
| trusted person / helper | personne de confiance | Key holder for Myself |
| strong mode | mode fort | Device Owner; lowercase in running text |
| light mode | mode léger | No reset |
| open mode | mode ouvert | Myself block-list mode |
| Device Owner | propriétaire de l’appareil | Keep technical when on status/debug screens |
| maintenance | maintenance | PIN-protected screen |
| maintenance PIN | code PIN de maintenance | |
| release the phone | libérer le téléphone | End Device Owner / light protection |
| lift the lock | lever le verrouillage | Temporary |
| pair / pairing | associer / association | Phone ↔ household |
| sync | synchronisation | |
| rules | règles | Parent-set policy |
| approvals | validations | Waiting parent decisions |
| request | demande | From phone to parents |
| more time | plus de temps | Time-limit extension |
| school time | temps scolaire | Schedule kind |
| bedtime | coucher | Schedule kind; silent night |
| time limit | limite de temps | Daily / per-app |
| web filter | filtre web | |
| Private DNS | DNS privé | Android Settings term |
| allowlist / allowed apps | applications autorisées | Avoid *liste blanche* |
| block list | liste de blocage | Open mode |
| approved contacts | contacts approuvés | |
| SOS | SOS | Keep as SOS |
| Find | Localiser | Location on request |
| check-in | pointage | “Are you okay?” style |
| weekly summary | résumé hebdomadaire | |
| family agreement | accord familial | |
| family inbox | messagerie familiale | |
| extended family | famille élargie | |
| catalog | catalogue | Approved app installs |
| key | clé | Myself delay / trusted approval |
| Mild / Firm / Strict | Souple / Ferme / Strict | Myself strictness levels |
| emergency openings | ouvertures d’urgence | Myself offline overrides |
| helpline | ligne d’écoute | Support numbers |
| Screen Time (Apple) | Temps d’écran | Apple’s French Settings name |
| Downtime (Apple) | Temps d’arrêt | Apple’s French Settings name |
| Communication Limits | Limites de communication | Apple |
| Family Sharing | Partage familial | Apple |
| Contacts Only | Contacts uniquement | Apple / child iPhone |

## UI chrome

| English | French (vous / tu) |
|---|---|
| Save | Enregistrer |
| Cancel | Annuler |
| Back | Retour |
| Try again | Réessayer |
| Log out | Se déconnecter |
| Language | Langue |
| Settings | Réglages |
| Add phone | Ajouter un téléphone |
| Remove | Supprimer |
| Edit | Modifier |
| Close | Fermer |
| optional | facultatif |

## Address examples

- Parent: « Choisissez la langue du téléphone. »
- Child: « Cette appli est fermée pour le moment. » / « Tes parents choisissent… » (shield)
- Mail/push to parent: always *vous*.

## Prefer / avoid

| Prefer | Avoid | Why |
|---|---|---|
| filtre web | contrôle parental (as product name) | Brand guide |
| mode fort / mode léger | lockdown / confinement | Tone |
| foyer | ménage | Warmer, clearer for families |
| validations | approbations (ok if needed) | Match *Approvals* nav calmly |
| code PIN | mot de passe | PIN is a PIN |
| applications | apps (ok in child UI if short) | *appli* is fine for children |

## Open choices (confirm while translating)

1. **Approvals** nav → *Validations* vs *Demandes* vs *Approbations*
2. **Household** → *Foyer* vs *Famille* (lean *Foyer*; *Famille* clashes with family inbox)
3. **Release the phone** → *Libérer le téléphone* vs *Retirer Plainphone*
4. **Locked** status → *Verrouillé* vs *Protégé* (status screens may stay closer to *Locked*)
