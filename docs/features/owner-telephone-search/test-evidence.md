# Owner telephone search — HTTP acceptance evidence

| Readiness | Value |
| --- | --- |
| Specification | Ready for Development, pending human approval of this reconciliation |
| Implementation | Not started |
| Merge | Not Ready for Merge |

Status of this run: RED. The tests compile and run. All four fail because V1 `listOwners` does not apply `telephone`. This run is executed controller evidence. It is not service evidence, security evidence, or a green acceptance result.

## Activity boundary

| Activity | What is known |
| --- | --- |
| Official 45-minute assignment recording | Completed. The recording ended while this test execution was still in progress. The recording-end clock time is not recorded in this document. |
| Maven completion | 2026-12-03T15:40:45+02:00. This is the completion time of the executed command. It is not a recording-end timestamp. |
| Evidence collection | After the recording. The Surefire TXT was read after Maven completed. This reconciliation did not rerun Maven. |
| Documentation reconciliation | After the recording. It produced the current feature documents. It was not part of the recording. |
| Independent review | After the recording. See `independent-review.md`. Dated 2026-12-03. |
| Publication | Not performed by this reconciliation. |

## Command

Working directory: repository root.

`/usr/bin/java` did not resolve a runtime. The executed run set `JAVA_HOME` to the installed Temurin 17 home. The command below is historical evidence of that run.

```
JAVA_HOME=/Library/Java/JavaVirtualMachines/temurin-17.jdk/Contents/Home ./mvnw -o test -Dtest=OwnerTelephoneSearchAcceptanceTests
```

Portable equivalent, not executed:

```
./mvnw -o test -Dtest=OwnerTelephoneSearchAcceptanceTests
```

Run that equivalent from the repository root with a JDK 17 `java` already available to the Maven wrapper. It was not the command that produced the results below.

Exit code: 1

Finished at: 2026-12-03T15:40:45+02:00

Class: `OwnerTelephoneSearchAcceptanceTests`

Infrastructure: standalone `MockMvcBuilders.standaloneSetup` on the existing `OwnerRestControllerV1`, with `ExceptionControllerAdvice`, `ApplicationTestConfig`, and `OwnerMapper`. `@WithMockUser(roles = "OWNER_ADMIN")` is present on each test method. Standalone MockMvc does not install the security filter chain, so these tests do not prove authorization. Stubs use the current methods only: `findAllOwners` and `findOwnerByLastName`. The fixture is the four controller owners with ids 1–4 and telephones `6085551023`, `6085551749`, `6085558763`, and `6085553198`.

The fourth test requests `lastName=Nobody&telephone=6085551749`. It does not request an empty surname.

## Results

| Test | Expected | Actual | Failure |
| --- | --- | --- | --- |
| `exactTelephoneReturnsOnlyMatchingOwner` | HTTP 200, JSON length 1, id 2, telephone `6085551749` | HTTP 200, JSON length 4 | `JSON path "$.length()" expected:<1> but was:<4>` |
| `unknownTelephoneReturnsEmptyOk` | HTTP 200, `application/json`, length 0 | HTTP 200, JSON length 4 | `JSON path "$.length()" expected:<0> but was:<4>` |
| `lastNameAndTelephoneBothNarrowTheList` | HTTP 200, JSON length 1, id 2 | HTTP 200, JSON length 2 | `JSON path "$.length()" expected:<1> but was:<2>` |
| `activeTelephoneWithNoMatchReturnsEmptyOk` | HTTP 200, `application/json`, length 0 | HTTP 404 | `Status expected:<200> but was:<404>` |

No test failed to compile. Surefire reported `Errors: 0`. None failed on authentication or on a missing fixture field. Status and content type matched until the assertion that required telephone filtering.

The Surefire TXT `org.springframework.samples.petclinic.rest.controller.OwnerTelephoneSearchAcceptanceTests.txt` confirms tests run 4, failures 4, errors 0, skipped 0, and the four assertion messages above. That file does not contain the Maven completion clock time. The clock time is the historical timestamp preserved above.

## Failure reasons

`listOwners(String lastName)` does not read `telephone`.

- With no `lastName`, the stubbed `findAllOwners` result is returned unchanged, so both an exact number and `0000000000` return all four owners.
- With `lastName=Davis`, the stubbed surname pair is returned unchanged, so Betty and Harold both remain.
- With `lastName=Nobody`, the stubbed empty surname result still becomes HTTP 404. An active telephone does not turn that result into HTTP 200 and `[]`.

## Test summary

```
Tests run: 4, Failures: 4, Errors: 0, Skipped: 0
BUILD FAILURE
```

Surefire: `maven-surefire-plugin:3.5.6:test` on `spring-petclinic-rest`. There are test failures.

## What this run does not prove

- Service filtering, `OwnerListResult`, or any repository profile.
- AC-3, AC-4, AC-6, AC-7, AC-8, AC-10, AC-11, AC-12, AC-13, or AC-14.
- The supplementary checks for empty telephone, whitespace-only telephone, eleven digits, and an explicitly empty `lastName`.
- Security enforcement. A future AC-13 check must use security-enabled Spring MVC, record the current rejection of `GET /api/owners` for a non-`OWNER_ADMIN` caller, and confirm that adding `telephone` leaves that status unchanged.
- The ten-owner baseline.
