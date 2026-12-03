# Independent review — owner telephone search

| Field | Value |
| --- | --- |
| Review date | 2026-12-03 |
| Review type | Post-recording documentation reconciliation |
| Specification recommendation | Ready for Development, subject to human approval |
| Implementation | Not started |
| Merge recommendation | Not Ready for Merge |

This review checks the feature documents against the Java acceptance test and the Surefire TXT. It does not approve the feature for merge. Human review is still required. No production code, Java test, OpenAPI source, or Maven run was changed or repeated for this review.

## Scope and artefacts reviewed

Reviewed and updated in this reconciliation:

- `docs/features/owner-telephone-search/requirements.md`
- `docs/features/owner-telephone-search/technical-design.md`
- `docs/features/owner-telephone-search/test-evidence.md`
- `docs/features/owner-telephone-search/handover.md`

Read to check the findings. Not modified:

- `src/test/java/org/springframework/samples/petclinic/rest/controller/OwnerTelephoneSearchAcceptanceTests.java`
- Surefire TXT `target/surefire-reports/org.springframework.samples.petclinic.rest.controller.OwnerTelephoneSearchAcceptanceTests.txt`
- `OwnerRestControllerV1.listOwners`, `ClinicService`, `ClinicServiceImpl`, the three `OwnerRepository` surname queries, `OwnerMapper.toOwnerDtoCollection`, `ExceptionControllerAdvice`, `BasicAuthenticationConfig`, `src/test/resources/application.properties`, and the `performBeanValidation` generator flag

Source reading confirmed the current controller signature, the empty-collection HTTP 404, standalone MockMvc in the RED class, repository prefix queries, and the absence of a `ConstraintViolationException` handler. It did not execute the application.

## Findings

| ID | Severity | Resolution | Affected document |
| --- | --- | --- | --- |
| REV-01 | High | Resolved in documentation. Readiness is split into specification, implementation, and merge. The specification is proposed Ready for Development pending human approval. Implementation has not started. Merge is Not Ready for Merge. Final approval is not claimed. | `requirements.md`, `technical-design.md`, `test-evidence.md`, `handover.md` |
| REV-02 | High | Resolved in documentation. Definition of Done item 3 now places exact telephone filtering in the shared `ClinicService` implementation. All three profiles use existing `findAll` and `findByLastName`. Repository implementations stay unchanged. | `requirements.md`, `technical-design.md`, `handover.md` |
| REV-03 | High | Resolved in documentation. Functional requirement 4 and the decision table now keep HTTP 404 when telephone is absent or inactive and no owners exist, including an empty unfiltered list. An active telephone with an empty result stays HTTP 200 and `[]`. | `requirements.md`, `technical-design.md` |
| REV-04 | Medium | Resolved in documentation. An explicitly empty `lastName` remains a supplied surname. Repository-specific surname behaviour is preserved and the active telephone filter applies to those candidates. Surname normalization is excluded. The fourth RED test is identified as `lastName=Nobody`. | `requirements.md`, `technical-design.md`, `test-evidence.md`, `handover.md` |
| REV-05 | Medium | Resolved in documentation. Future checks for empty telephone, whitespace-only telephone, eleven digits, and explicitly empty `lastName` are listed as supplementary verification. Acceptance criteria remain numbered 1–14. | `requirements.md`, `technical-design.md`, `handover.md` |
| REV-06 | High | Resolved in documentation. AC-13 planned verification uses security-enabled Spring MVC, records the current non-`OWNER_ADMIN` rejection, and compares the telephone call with that baseline. Standalone MockMvc is recorded as insufficient. The baseline status was not measured in this review. | `technical-design.md`, `test-evidence.md`, `handover.md` |
| REV-07 | Medium | Resolved in documentation. The proposed V1 contract text is HTTP 200 with an owner array that may be empty for an active telephone, the existing conditional HTTP 404 for an empty inactive result, and no new telephone-format HTTP 400. `openapi.yml` was not edited. | `requirements.md`, `technical-design.md`, `handover.md` |
| REV-08 | Medium | Resolved in documentation. The recording, Maven completion, evidence collection, this reconciliation, independent review, and publication are separate. The recording ended during test execution. The recording-end clock time is not invented. Maven completion 2026-12-03T15:40:45+02:00 is preserved. | `test-evidence.md`, `handover.md`, this file |
| REV-09 | Low | Resolved in documentation. Working directory is “repository root”. The executed `JAVA_HOME` command is kept as historical evidence. A portable `./mvnw` command is shown and marked not executed. | `test-evidence.md`, `handover.md` |
| REV-10 | Medium | Resolved in documentation. Invalid telephone values are ignored and can therefore return a broader owner list. That usability and data-minimisation trade-off is accepted. Authorization is unchanged. The behaviour is not altered. | `requirements.md`, `technical-design.md`, `handover.md` |
| REV-11 | Medium | Resolved in documentation. `ClinicService.findListedOwners(String, String)` returns `OwnerListResult` in `org.springframework.samples.petclinic.service`, with `Collection<Owner> owners` and `boolean telephoneActive`. The service sets the flag once. The controller uses `OwnerMapper`. Marked as a post-recording design clarification. The record was not created. | `technical-design.md`, `handover.md` |
| REV-12 | High | Resolved in documentation. The claim that a generated telephone pattern would necessarily return HTTP 400 is removed. A generated constraint could reject inactive values before the business rule. The telephone HTTP status of that constraint is unverified. The earlier V2 method-validation observation of HTTP 500 is identified as V2 evidence, not a telephone result. The parameter stays unconstrained. | `technical-design.md`, `handover.md` |
| REV-13 | High | Resolved in documentation. The inventory names the four methods in `OwnerTelephoneSearchAcceptanceTests` and separates controller assertions, service integration, security-enabled MVC, and future runtime verification. AC-3, AC-4, AC-6, AC-7, AC-13, and AC-14 each have planned verification. Existing RED assertions and the Surefire counts are unchanged. | `technical-design.md`, `test-evidence.md`, `handover.md` |

## Confirmed RED results

Confirmed from `OwnerTelephoneSearchAcceptanceTests` and the Surefire TXT. This review did not rerun the tests.

| Item | Value |
| --- | --- |
| Tests executed | 4 |
| Failures | 4 |
| Errors | 0 |
| Skipped | 0 |
| Maven completion | 2026-12-03T15:40:45+02:00, preserved from the existing evidence record. The TXT confirms the counts and assertion messages and does not itself contain this clock time. |

| Test | Assertion confirmed in source and TXT |
| --- | --- |
| `exactTelephoneReturnsOnlyMatchingOwner` | `JSON path "$.length()" expected:<1> but was:<4>` |
| `unknownTelephoneReturnsEmptyOk` | `JSON path "$.length()" expected:<0> but was:<4>` |
| `lastNameAndTelephoneBothNarrowTheList` | `JSON path "$.length()" expected:<1> but was:<2>` |
| `activeTelephoneWithNoMatchReturnsEmptyOk` | `Status expected:<200> but was:<404>`. Request uses `lastName=Nobody`. |

## Executed evidence and planned verification

Executed:

- Four standalone-MockMvc controller assertions in `OwnerTelephoneSearchAcceptanceTests`.
- All four failed. Surefire reported no errors and no skipped tests.

Planned, and not executed:

- Service integration on `AbstractClinicServiceTests` and its four profile subclasses.
- Security-enabled MVC comparison for AC-13, after the baseline rejection is recorded.
- V2 ignore check, shared-number insert, and re-runs of the existing surname and validation tests.
- Runtime checks against the ten-owner baseline.
- Supplementary checks for empty telephone, whitespace-only telephone, eleven digits, and explicitly empty `lastName`.

The RED class does not stand in for those planned checks.

## Post-recording activity disclosure

The official recording ended while test execution was in progress. This review does not state a recording-end timestamp and does not state that the feature documents were finished during the recording.

After the recording: Maven reached the preserved completion time, the Surefire TXT was available, the four documents were reconciled to REV-01 through REV-13, and this review was written. Publication was not done here. No test was rerun.

## Remaining implementation limitations

- `findListedOwners` and `OwnerListResult` do not exist in source.
- `openapi.yml` does not yet document `telephone` or the conditional HTTP 404.
- The acceptance class is RED. AC-3, AC-4, AC-6, AC-7, AC-8, AC-10, AC-11, AC-12, AC-13, and AC-14 have no passing evidence.
- The AC-13 baseline rejection status has not been measured.
- The HTTP status of a hypothetical generated telephone constraint has not been measured.
- The H2 `VARCHAR(10)` versus reported `VARCHAR(255)` difference remains unexplained and is unchanged.
- Repository implementations are intentionally untouched, so profile coverage depends on future service tests.
- The recording-end clock time is unknown.

These are implementation and evidence limits. They are not open contradictions in the reconciled specification.

## Recommendation

Ready for Development, subject to human approval.

Implementation has not started. The feature is Not Ready for Merge. This review stops at documentation reconciliation.
