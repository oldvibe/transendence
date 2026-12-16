# Evaluation readiness

Snapshot: 2026-12-15, local `dev` HEAD `786f6cc`, plus uncommitted fixes in this audit. Earlier audit: `docs/audit-2026-12-15/`. This report covers reviewed paths and executed checks, not every line or threat.

The README claims 17 points from its listed modules; this pass did not independently demonstrate each module or inspect the official subject and correction PDFs, which were unavailable. Therefore no points can be confirmed and no claim of passing the evaluation is made. Previous evaluation audit and its estimates are historical: `docs/audit-2026-12-15/EVALUATION_READINESS.md`.

Before evaluation obtain the official documents, map each claimed module to its criteria, demonstrate it with the team, verify HTTPS and one-command clean startup, verify Chrome and mobile layouts, and have team members confirm README roles and approve legal text.

## Second pass, 2026-12-15

The subject and correction PDFs are still missing, so no module is confirmed against its official wording.

| | Points |
|---|---|
| Claimed in the README | 17 |
| Features that worked in this pass | 15 |
| Google sign-in and design system, not demonstrated here | 2 |
| Required, according to the README | 14 |

Losing one major module from the 15 gives 13, so prepare Google sign-in and the design system too. Risks to check in the PDFs: whether user interaction needs private messages (the app only has a global chat), and whether advanced search needs more than a restaurant name search plus filters.

The README still has `TODO` for logins, 42 roles, pull request reviewers, two individual contributions and AI use.

## Third pass, 2026-12-16

The subject and correction PDFs were available this time. This compares the modules with the subject; the evaluators decide.

| Module | Pts | Evidence in the project | Risk |
|---|---|---|---|
| Frontend and backend frameworks | 2 | Angular 21, Spring Boot 4 | Low |
| Real-time features | 2 | Chat, presence, reconnection checked in Chrome | Low |
| User interaction | 2 | Chat, profile, friends | Low: the chat is global, the subject asks for a basic chat |
| Standard user management | 2 | Profile, avatar with default, friends online | Low |
| Advanced permissions | 2 | Roles, admin page, disable, delete | Medium: "edit users" is role and status, not the name or email |
| ORM | 1 | Hibernate | Low |
| Three languages | 1 | en, fr, ar | Low |
| Right to left | 1 | Arabic layout | Low |
| Advanced search | 1 | Filters, sorting, pagination | Low |
| Two-factor authentication | 1 | Code and recovery codes | Low |
| Design system | 1 | 12 components listed in the README | Low: prepare the demo |
| Google sign-in | 1 | Tests only in this pass | Medium: needs the demo machine's client ID |

Claimed: 17. Without the two medium risks: 14.
