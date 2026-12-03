# Owner telephone search — development handover

| Readiness | Value |
| --- | --- |
| Specification | Ready for Development, pending human approval of this reconciliation |
| Implementation | Not started |
| Merge | Not Ready for Merge |

Requirements and the shared service-filter design are specified for development. They are not a merge approval. Production code is unchanged. One HTTP test class has been executed and is RED.

Sources: `requirements.md`, `technical-design.md`, `test-evidence.md`, `independent-review.md`.

## Activity boundary

| Activity | What is known |
| --- | --- |
| Official 45-minute assignment recording | Completed. It ended while `OwnerTelephoneSearchAcceptanceTests` was still running. The recording-end clock time is not recorded here. This handover was not completed during the recording. |
| Maven completion | 2026-12-03T15:40:45+02:00, preserved from the executed run. This is not a recording-end timestamp. |
| Evidence collection | After the recording, from the completed Surefire TXT and the test source. Maven was not rerun for this reconciliation. |
| Documentation reconciliation | After the recording. Review findings REV-01 through REV-13 were applied to these documents. |
| Independent review | After the recording. `independent-review.md`, review date 2026-12-03. |
| Publication | Not performed by this reconciliation. |

## Implementation scope

V1 `GET /petclinic/api/owners` (`listOwners`) gains an optional `telephone` query string with no pattern, minLength, or maxLength. A raw value matching `^[0-9]{10}$` is an exact `String.equals` filter on `Owner.telephone`. Any other raw value is ignored, so an authorized caller can receive a broader owner list. That usability and data-minimisation trade-off is accepted. Authorization stays `OWNER_ADMIN`.

`lastName` stays a prefix match. An explicitly empty `lastName` remains a supplied surname. The service does not normalize it. When an active telephone participates and nothing matches, the response is HTTP 200 and `[]`. An empty result stays HTTP 404 when telephone is absent or inactive, including when the unfiltered list contains nobody. V2 is unchanged.

`ClinicService.findListedOwners(String lastName, String telephone)` returns `OwnerListResult`, a Java 17 record in `org.springframework.samples.petclinic.service` with `Collection<Owner> owners` and `boolean telephoneActive`. The service sets the flag once. The controller maps `owners` with the existing `OwnerMapper.toOwnerDtoCollection`. This return type is a post-recording design clarification. It is not implemented.

| Component | Expected change |
| --- | --- |
| `src/main/resources/openapi.yml` | Optional `telephone` on `listOwners` only. No validation pattern. Document HTTP 200 with an owner array that may be empty for an active telephone, and document the existing conditional HTTP 404 for an empty inactive result. No telephone-format HTTP 400. Not edited yet. |
| Generated `OwnersApi` | `listOwners(String lastName, String telephone)` from the existing generator settings. Leave the parameter unconstrained. A generated constraint could reject inactive values before the business rule runs. The HTTP status of that hypothetical telephone constraint is unverified. Earlier V2 method-validation observations returned HTTP 500. |
| `OwnerListResult` | New service-package record. Not implemented. |
| `ClinicService`, `ClinicServiceImpl` | Add `findListedOwners`. Reuse `findByLastName` and `findAll`, evaluate activation once, then `equals` when the value is active. |
| `OwnerRestControllerV1.listOwners` | Consume `OwnerListResult`. HTTP 404 only for an empty inactive result. |
| `OwnerRepository` and its three implementations | No change. All three profiles support the filter through those existing methods. |
| `OwnerRestControllerV2`, `Owner`, schema, `pom.xml`, configuration | No change. |

## Acceptance criteria and coverage

Criteria 1–14 are defined in `requirements.md`. Supplementary checks for empty telephone, whitespace-only telephone, eleven digits, and an explicitly empty `lastName` are planned and are not extra criteria.

Executed coverage is only `OwnerTelephoneSearchAcceptanceTests`: four controller assertions on standalone MockMvc, a mocked `ClinicService`, and the four-owner fixture. They do not exercise the service filter, repository profiles, security, or the ten-owner baseline.

| Executed test | Criterion touched | Layer | Result |
| --- | --- | --- | --- |
| `exactTelephoneReturnsOnlyMatchingOwner` | 1, on the four-owner fixture | Controller assertion. Stubs `findAllOwners`. | Failed. Length 4, expected 1. |
| `unknownTelephoneReturnsEmptyOk` | 2, on that fixture | Controller assertion. Stubs `findAllOwners`. | Failed. Length 4, expected 0. |
| `lastNameAndTelephoneBothNarrowTheList` | 5, Betty and Harold stub | Controller assertion. Stubs `findOwnerByLastName("Davis")`. | Failed. Length 2, expected 1. |
| `activeTelephoneWithNoMatchReturnsEmptyOk` | 9, `lastName=Nobody`, not an empty surname | Controller assertion. Stubs an empty collection from `findOwnerByLastName("Nobody")`. | Failed. HTTP 404, expected 200. |

| Criterion | Planned verification | Executed? |
| --- | --- | --- |
| 3. Formatted `608-555-1749` | Service integration: same ids as `findAll`, `telephoneActive == false`. Controller: HTTP 200, no telephone-format HTTP 400. | No |
| 4. Trailing space and `608555174` | Service integration: unfiltered ids, `telephoneActive == false`, both raw values. | No |
| 6. `Davis` plus `6085553198` | Service integration on all four profiles: id set `{4}`, `telephoneActive == true`. | No |
| 7. `Davis` alone | Re-run `shouldFindOwnersByLastName` and `testGetOwnersListSuccess`. Service assertion: omitted and inactive telephone with `Davis` returns `{2, 4}` and `telephoneActive == false`. | No |
| 13. Authorization unchanged | Security-enabled Spring MVC. Record the current rejection of `GET /api/owners` for a caller who is not `OWNER_ADMIN`, then confirm `telephone=6085551749` returns that same status. Standalone MockMvc does not prove this. The baseline status is not yet measured. | No |
| 14. Create and update validation | Re-run `shouldRejectInvalidTelephoneOnCreate`, `shouldRejectInvalidTelephoneOnUpdate`, and `ValidatorTests.shouldRejectInvalidTelephone`. No new test. | No |

Criteria 8, 10, 11, and 12 also have planned service, controller, or V2 checks in `technical-design.md` and have no executed result in this handover. Existing surname and validation tests were not run, so they are not recorded as passing.

## RED results

Command, from the repository root, with Temurin 17 because `/usr/bin/java` did not resolve a runtime. Historical executed command:

```
JAVA_HOME=/Library/Java/JavaVirtualMachines/temurin-17.jdk/Contents/Home ./mvnw -o test -Dtest=OwnerTelephoneSearchAcceptanceTests
```

Portable equivalent, not executed, from the repository root when JDK 17 is already on the path used by the wrapper:

```
./mvnw -o test -Dtest=OwnerTelephoneSearchAcceptanceTests
```

Exit code 1. Finished 2026-12-03T15:40:45+02:00. Tests run: 4. Failures: 4. Errors: 0. Skipped: 0. Build failure.

| Test | Expected | Actual |
| --- | --- | --- |
| `exactTelephoneReturnsOnlyMatchingOwner` | HTTP 200, length 1, id 2 | HTTP 200, length 4 |
| `unknownTelephoneReturnsEmptyOk` | HTTP 200, length 0 | HTTP 200, length 4 |
| `lastNameAndTelephoneBothNarrowTheList` | HTTP 200, length 1 | HTTP 200, length 2 |
| `activeTelephoneWithNoMatchReturnsEmptyOk` | HTTP 200, length 0 | HTTP 404 |

`listOwners(String lastName)` does not read `telephone`. `findAllOwners` and `findOwnerByLastName` results are returned as stubbed. The empty collection stubbed for `lastName=Nobody` is still HTTP 404. Authentication and fixture fields were not the cause. Surefire reported no compilation errors. The Surefire TXT confirms the four failures, zero errors, and zero skipped tests.

## Remaining work

1. Add `OwnerListResult` and `findListedOwners`. The service evaluates telephone activation once. The controller consumes that result and uses `OwnerMapper`.
2. Add the OpenAPI parameter without a pattern, document HTTP 200 and the existing conditional HTTP 404 on V1 `listOwners`, and regenerate `OwnersApi` with the current plugin settings. Do not edit `pom.xml`.
3. Keep repository implementations unchanged. All three profiles are covered by the shared service filter and the existing repository methods.
4. Point the HTTP tests at `findListedOwners` once it exists. Keep the current RED assertions and the existing surname assertions.
5. Add the unexecuted service assertions, including shared numbers, inactive values, Harold's number `6085553198`, and the supplementary empty, whitespace, eleven-digit, and empty-surname checks, on `AbstractClinicServiceTests`.
6. Add the V2 ignore check. Add the AC-13 comparison on security-enabled Spring MVC after recording the baseline rejection. Re-run the existing surname and create/update validation tests and record those results.
7. Re-run `OwnerTelephoneSearchAcceptanceTests` and confirm green only after the assertions pass. Do not treat the current RED run as acceptance.

## Risks, assumptions, and limitations

- A telephone-only search loads every owner. `Owner.pets` is eager, so non-matching pets are loaded and discarded.
- There is no telephone index, and none will be added. The surname query still runs first when `lastName` is supplied, including when it is an empty string.
- H2 `schema.sql` says `VARCHAR(10)`. Runtime metadata has reported `VARCHAR(255)`. The cause is unknown. Equality uses the mapped string.
- Duplicate numbers stay legal. Every exact match is returned.
- Formatted input is not normalized. `608-555-1749` must not filter and must not return HTTP 400. Ignoring it shows the broader owner list to an already authorized caller. That trade-off is accepted.
- The HTTP status of a generated telephone pattern is unverified. Leave the parameter unconstrained. Do not assume HTTP 400.
- Surname `LIKE` case rules stay database-specific. Empty `lastName` is not normalized.
- The executed tests mock the service and use standalone MockMvc. They do not prove `String.equals`, any repository profile, or security.
- The HTTP fixture has four owners. It does not prove the ten-owner baseline in criteria 1–10.
- Assumption: one `telephone` query value. Repeated parameters are out of scope.
- Assumption: `performBeanValidation` stays true, so the new parameter must not carry a schema pattern, minLength, or maxLength.

## Delivery readiness

Specification: Ready for Development, subject to human approval of this reconciliation. Implementation has not started. Merge: not ready. The RED HTTP failures match the missing filter. Implementation, `OwnerListResult`, the OpenAPI edit, service-profile tests, V2 and security-enabled authorization checks, supplementary checks, and a green run of the acceptance tests are still outstanding.
