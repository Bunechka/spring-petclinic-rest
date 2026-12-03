# Owner telephone search (V1)

| Readiness | Value |
| --- | --- |
| Specification | Ready for Development, pending human approval of this reconciliation |
| Implementation | Not started |
| Merge | Not Ready for Merge |

The behaviour in this document is the approved business behaviour. This reconciliation does not grant final approval. Human review is still required. No production code has been written for this feature.

This specification covers `listOwners` only: `GET /petclinic/api/owners` (`operationId: listOwners`). The servlet mapping under test is `/api/owners`. The external URL includes the context path `/petclinic`.

## Business objective

A clinic receptionist who already has the owner-admin role can find pet owners by an exact telephone number on the existing V1 owner list.

## User story

As a clinic receptionist signed in with `OWNER_ADMIN`, I want to search owners by an exact telephone number, including together with a last name, so that I can open the matching owner records.

The actor in the business story is the receptionist. The system role stays `ROLE_OWNER_ADMIN` (`Roles.OWNER_ADMIN`). This story does not add a receptionist role.

## Business requirements

1. The receptionist can retrieve every owner whose stored telephone equals the supplied number.
2. More than one owner may share a number. The search returns all of them.
3. A last name and a usable telephone may be supplied together. Both narrow the list.
4. A telephone value the system cannot use as a search key leaves the current list behavior unchanged.
5. A usable telephone that matches nobody returns a successful empty list.
6. Create and update of an owner are unchanged. Their ten-digit telephone rule is not a search-input rule.

## Functional requirements

1. Add an optional query parameter `telephone` to V1 `listOwners`.
2. The parameter is active only when its raw value matches `^[0-9]{10}$`. Comparison is exact equality with the stored `Owner.telephone` string. Do not trim, remove separators, or add a country code.
3. An omitted `telephone`, an empty value, or any raw value that fails that pattern is inactive. The server ignores it. It does not return HTTP 400.
4. When `telephone` is absent or inactive and `lastName` is absent, preserve the current unfiltered list. Return HTTP 200 and the owner array when owners exist. When no owners exist, preserve the current HTTP 404 response.
5. When `telephone` is absent or inactive and `lastName` is supplied, apply only the existing last-name prefix search (`lastName` plus a trailing wildcard). A supplied value includes an explicitly empty surname (`lastName=`). That empty string remains a surname argument. Do not trim it or replace it with the unfiltered list. Preserve each repository's current surname behaviour and its current status handling, including HTTP 404 when that search returns nobody.
6. When `telephone` is active and `lastName` is absent, return owners whose telephone equals the value.
7. When `telephone` is active and `lastName` is supplied, including an explicitly empty surname, start from that surname's existing candidates and keep the owners whose telephone equals the value.
8. When an active `telephone` participates and the combined result is empty, return HTTP 200 and a JSON array with no elements. This is the approved exception to the current V1 rule that an empty owner collection returns HTTP 404.
9. A non-empty result remains HTTP 200 and a JSON array of `Owner` objects, the same representation `listOwners` returns today.
10. Authorization is unchanged: `hasRole(@roles.OWNER_ADMIN)`. Callers who fail that rule receive the same response they receive today for `listOwners`.
11. The behaviour holds for every existing `OwnerRepository` profile (`spring-data-jpa`, `jpa`, and `jdbc`). Exact telephone filtering is performed once in the shared `ClinicService` implementation. Each profile supports it through the existing `findAll` and `findByLastName` methods. Repository implementations are not changed.

## Acceptance criteria

Baseline data means the seeded owners in which telephone `6085551749` belongs to owner id 2, `6085553198` belongs to owner id 4, and `lastName=Davis` returns owner ids 2 and 4. The unfiltered list returns HTTP 200 and 10 owners. Criteria state sets of ids unless an order is already fixed by the current API.

1. `GET /petclinic/api/owners?telephone=6085551749` with `OWNER_ADMIN` returns HTTP 200 and a JSON array whose owner id set is `{2}`.
2. `GET /petclinic/api/owners?telephone=0000000000` with `OWNER_ADMIN` returns HTTP 200, `Content-Type: application/json`, and a body of `[]`.
3. `GET /petclinic/api/owners?telephone=608-555-1749` with `OWNER_ADMIN` returns HTTP 200 and the same owner id set as `GET /petclinic/api/owners` (10 owners on the baseline).
4. `GET /petclinic/api/owners?telephone=6085551749 ` (trailing space) and `GET /petclinic/api/owners?telephone=608555174` with `OWNER_ADMIN` each return the same owner id set as the unfiltered list.
5. `GET /petclinic/api/owners?lastName=Davis&telephone=6085551749` with `OWNER_ADMIN` returns HTTP 200 and owner id set `{2}`.
6. `GET /petclinic/api/owners?lastName=Davis&telephone=6085553198` with `OWNER_ADMIN` returns HTTP 200 and owner id set `{4}`.
7. `GET /petclinic/api/owners?lastName=Davis` with `OWNER_ADMIN` returns HTTP 200 and owner id set `{2, 4}`.
8. `GET /petclinic/api/owners?lastName=Nobody` with `OWNER_ADMIN` returns HTTP 404.
9. `GET /petclinic/api/owners?lastName=Nobody&telephone=6085551749` with `OWNER_ADMIN` returns HTTP 200 and `[]`.
10. `GET /petclinic/api/owners?lastName=Nobody&telephone=abc` with `OWNER_ADMIN` returns HTTP 404.
11. Given two persisted owners with the same ten-digit telephone, and no last name, an active search for that number returns HTTP 200 and both owner ids.
12. `GET /petclinic/api/v2/owners?telephone=6085551749` returns the same page the caller gets from `GET /petclinic/api/v2/owners` without `telephone`.
13. A caller who is not `OWNER_ADMIN` receives the same status for `GET /petclinic/api/owners?telephone=6085551749` as for `GET /petclinic/api/owners`.
14. Creating or updating an owner with a non-ten-digit telephone still fails with the current validation response. A valid ten-digit telephone is still accepted.

Criteria 1–14 are the complete acceptance set. The supplementary checks below are not additional criteria and do not change these numbers.

## Supplementary verification checks

These checks are derived from the approved rules. They are planned verification. They are not new business requirements, and they have not been executed.

| Check | Approved rule under test |
| --- | --- |
| `telephone=` (empty) | Inactive. Same response as the same call without `telephone`, including HTTP 404 when that result is empty. |
| Whitespace-only `telephone` | Inactive. Same response as the call without `telephone`. |
| Eleven digits | Inactive. Same response as the call without `telephone`. |
| Explicitly empty `lastName` (`lastName=`) | Supplied surname. Keep the existing repository-specific surname candidates and, when `telephone` is active, apply the telephone filter to those candidates. Do not normalize the surname. |

The executed RED test `activeTelephoneWithNoMatchReturnsEmptyOk` calls `lastName=Nobody&telephone=6085551749`. It does not call an empty surname.

## Input and response decision table

The caller is `OWNER_ADMIN`. “Active telephone” means the raw query value matches `^[0-9]{10}$`. “Omitted” means the query parameter was not sent. An explicitly empty `lastName` is supplied, not omitted. “Last-name rule” means the current prefix search on the supplied value, with repository-specific matching left as it is, including HTTP 404 when that search returns nobody.

| `lastName` | `telephone` | Decision | HTTP | Body |
| --- | --- | --- | --- | --- |
| Omitted | Omitted | Current unfiltered list | 200 when any owner exists; 404 when none exist | Owner array, or the current empty 404 response |
| Supplied, including `""` | Omitted or inactive | Last-name rule only. No surname normalization. | 200 if any owner matches; 404 if none | Owner array, or the current empty 404 response |
| Omitted | Active | Exact telephone equality | 200 | JSON array of every match, or `[]` |
| Supplied, including `""` | Active | Existing surname candidates, then exact telephone | 200 | JSON array of every match, or `[]` |
| Any | Inactive (`608-555-1749`, `abc`, `608555174`, trailing or other spaces, empty, whitespace only, eleven digits) | Ignore `telephone` | Same as the row for that `lastName` with `telephone` omitted | Same as that row |

When `telephone` is absent or inactive and no owners remain, the response stays the current HTTP 404. An active telephone whose result is empty returns HTTP 200 and `[]`.

No row returns HTTP 400 because of `telephone`.

## Accepted usability and data-minimisation trade-off

An inactive telephone is ignored on purpose. An `OWNER_ADMIN` caller then receives the broader current list: every owner, or the surname matches. That list can contain more owner data than a rejecting or empty-result rule would return. The trade-off is accepted. Authorization stays `OWNER_ADMIN`. This behaviour is not to be changed.

## Scope exclusions

- V2 `listOwnersPage`, its paging, and its empty-page response.
- A new receptionist role, and any change to `OWNER_ADMIN`.
- A uniqueness constraint on `owners.telephone`.
- A change to the column type, length, or indexes. The static H2 script says `VARCHAR(10)` and runtime metadata has reported `VARCHAR(255)`. The cause is unknown and this feature does not decide it.
- Normalization of formatted telephone input.
- Normalization of `lastName`, including an explicitly empty surname.
- Create, update, and delete owner validation.
- Repeated `telephone` query parameters. One value is in scope.
- A new sort order for telephone matches.
- ETag behavior. Leave the current headers as they are.

## Definition of Done

These items are the implementation exit criteria. None of them is met. Meeting them is future work and is separate from specification readiness.

1. The OpenAPI definition for `listOwners` documents optional `telephone` and states that a non-matching raw value is ignored, not rejected. The published contract must not turn an inactive telephone into HTTP 400. It documents HTTP 200 with an owner array that may be empty for an active telephone, and it documents the existing HTTP 404 when an empty result has an absent or inactive telephone.
2. V1 `listOwners` implements the decision table.
3. Exact telephone filtering belongs to the shared `ClinicService` implementation. All three repository profiles support the behaviour through the existing `findAll` and `findByLastName` methods. Repository implementations are not changed. The last-name prefix behaviour stays as it is.
4. Automated tests cover every acceptance criterion above, including a shared-number case and the unchanged V2 call. The supplementary checks in this document are also run. They stay outside the fourteen criteria.
5. Existing last-name list tests still pass, including HTTP 404 when a surname search returns nobody and `telephone` is absent or inactive.
6. No schema migration and no uniqueness constraint are added.
7. Production behavior matches this document on the baseline data for criteria 1 through 10.

## Unresolved items

These items were checked when the behaviour was settled. They do not add approved behaviour. They also do not close human approval of this reconciliation.

1. The approval “keep the best practice” does not name a separate input rule. Exact match and “ignore a non-ten-digit value” are explicit, so formatted input is inactive and is not rewritten. Normalization is not approved. If normalization is later required, criteria 3 and 4 and the inactive-telephone row of the decision table must be revised before implementation changes.
2. The H2 telephone column-length difference remains unexplained. Search compares the stored string as it exists. This feature does not choose a length or a migration.
3. The current controller returns HTTP 404 for every empty owner list. That remains the rule when `telephone` is absent or inactive, including an unfiltered list that contains nobody. It is superseded only when an active `telephone` participates, including a combined filter with no rows. That exception is approved behaviour.
