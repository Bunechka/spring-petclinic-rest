# Owner telephone search — technical design

| Readiness | Value |
| --- | --- |
| Specification | Ready for Development, pending human approval of this reconciliation |
| Implementation | Not started |
| Merge | Not Ready for Merge |

This document specifies the implementation of `docs/features/owner-telephone-search/requirements.md`. It does not change production code. The `OwnerListResult` return type below is a post-recording technical design clarification. It was not implemented during the assignment recording, and it is not implemented now.

## Approved decisions

1. The telephone predicate is a shared filter in `ClinicServiceImpl`. It uses `String.equals` on the mapped `Owner.telephone`. Repository implementations do not gain a telephone predicate.
2. Existing surname search stays as it is. `findByLastName` remains a prefix match (`lastName + "%"`) in `SpringDataOwnerRepository`, `JpaOwnerRepositoryImpl`, and `JdbcOwnerRepositoryImpl`. An explicitly empty `lastName` is a supplied surname (`lastName != null`). The service passes that value through and does not normalize it. When `telephone` is absent or inactive, the candidate set and the HTTP 404 for an empty surname result are unchanged. An unfiltered list that contains nobody also stays HTTP 404.
3. No unrelated API, schema, dependency, or configuration change. The only contract edit is the optional `telephone` parameter on V1 `listOwners`, plus documentation of the existing conditional HTTP 404 on that operation. Do not change `pom.xml`, `application.properties`, profile files, or `schema.sql`.

Database filtering was compared and not selected. A SQL or JPQL predicate would be copied into three repositories. There is no `telephone` index to add, and the approved comparison is equality with the Java string.

## Approved API contract

`GET /petclinic/api/owners` (`operationId: listOwners`) gains one optional query parameter.

| Item | Approved value |
| --- | --- |
| Name | `telephone` |
| In | query |
| Required | false |
| Schema | `type: string` only |
| Pattern, minLength, maxLength | Omit all three |
| Meaning | Raw value matching `^[0-9]{10}$` limits the list to exact stored matches. Any other raw value is ignored. |
| Empty active result | HTTP 200 and `[]` |
| Empty inactive result | Existing HTTP 404, including when `lastName` is omitted and no owners exist |
| HTTP 400 for this parameter | Not added |
| `lastName` | Unchanged optional prefix. An explicit empty value stays a supplied surname. |
| Authorization | Unchanged `hasRole(@roles.OWNER_ADMIN)` |
| V2 `listOwnersPage` | Parameter not added |

### Proposed OpenAPI response documentation

`src/main/resources/openapi.yml` is not edited in this reconciliation. When implementation updates V1 `listOwners`, the operation documentation should state:

- HTTP 200 with an array of owner objects. The array may be empty when an active telephone participates.
- The existing HTTP 404 when the result is empty and `telephone` is absent or inactive. That conditional response belongs on this V1 operation. Today's operation documents HTTP 200, 304, and 500. `OwnerRestControllerV1.listOwners` already returns HTTP 404 for an empty collection.
- No new HTTP 400 whose cause is telephone format.

`performBeanValidation` stays `true` in the current generator configuration. Leave `telephone` unconstrained: no pattern, minLength, or maxLength. A generated constraint could reject an inactive value before the approved business logic runs. The HTTP status of that hypothetical telephone constraint has not been verified. An earlier observation of V2 `listOwnersPage` method validation, for `page=-1` and `size=101`, returned HTTP 500 with `ConstraintViolationException`. `ExceptionControllerAdvice` maps `MethodArgumentNotValidException` to HTTP 400 and any other `Exception` to HTTP 500, and it has no `ConstraintViolationException` handler. That V2 observation is not a telephone result and was not repeated for this reconciliation. Regeneration of `OwnersApi.listOwners(String lastName, String telephone)` is the required result of the contract edit, not a wider generator change.

## Internal service return

Post-recording clarification. The type is specified here and is not implemented.

Place a Java 17 record in the service package, beside `ClinicService`:

`src/main/java/org/springframework/samples/petclinic/service/OwnerListResult.java`

```java
package org.springframework.samples.petclinic.service;

import java.util.Collection;

import org.springframework.samples.petclinic.model.Owner;

public record OwnerListResult(Collection<Owner> owners, boolean telephoneActive) {}
```

That package matches this repository's layout: service contracts live in `org.springframework.samples.petclinic.service`, persistent entities live in `org.springframework.samples.petclinic.model`, and generated REST bodies live in `org.springframework.samples.petclinic.rest.dto`. The record is an internal service result, not a repository type and not an OpenAPI schema.

`ClinicService.findListedOwners(String lastName, String telephone)` returns `OwnerListResult`. The service sets `telephoneActive` once. The controller reads that flag and does not evaluate the pattern again. It maps `owners` with the existing `OwnerMapper.toOwnerDtoCollection`.

## Request-processing flow

1. `OwnerRestControllerV1.listOwners` receives the raw `lastName` and `telephone`.
2. It calls read-only `ClinicService.findListedOwners(String lastName, String telephone)`.
3. The service builds the candidate set with existing methods only:
   - `lastName == null` (parameter omitted): `ownerRepository.findAll()`.
   - `lastName != null`, including `""`: `ownerRepository.findByLastName(lastName)`. The service does not trim or replace the surname.
4. The service sets `telephoneActive` once: the value is non-null and `telephone.matches("^[0-9]{10}$")`. It does not trim or rewrite the telephone.
5. When `telephoneActive` is true, the service keeps every owner for which `telephone.equals(owner.getTelephone())`. When it is false, the candidate set is unchanged.
6. The service returns `new OwnerListResult(candidates, telephoneActive)`.
7. The controller maps `result.owners()` with the existing `OwnerMapper.toOwnerDtoCollection`.
8. Status: HTTP 404 only when `owners` is empty and `telephoneActive` is false. Every other result is HTTP 200, including `[]` when `telephoneActive` is true.

`ClinicService.findOwners(String, Pageable)` is not modified. V2 continues to ignore `telephone`.

## Changed-component inventory

| Component | Approved change |
| --- | --- |
| `src/main/resources/openapi.yml` | Add the `telephone` parameter on `listOwners` only, as specified above, and document HTTP 200 (array, possibly empty for an active telephone) and the existing conditional HTTP 404. Not edited in this reconciliation. |
| Generated `OwnersApi` | Signature becomes `listOwners(String lastName, String telephone)` from the existing generator settings. |
| `org.springframework.samples.petclinic.service.OwnerListResult` | New Java 17 record. Specified after the recording. Not implemented. |
| `OwnerRestControllerV1.listOwners` | Call `findListedOwners`. Map with `OwnerMapper`. Return HTTP 404 only for an empty inactive result. |
| `ClinicService` and `ClinicServiceImpl` | Add `findListedOwners` returning `OwnerListResult`. Reuse `findByLastName` and `findAll`, evaluate activation once, then apply `String.equals` when the raw telephone is active. |
| `OwnerRestControllerV1Tests` | Keep the current surname assertions. They are controller assertions on standalone MockMvc and do not prove security or the service filter. |
| `OwnerTelephoneSearchAcceptanceTests` | Existing RED controller assertions. Preserve them. They stub `findAllOwners` and `findOwnerByLastName` because `findListedOwners` does not exist yet. |
| `AbstractClinicServiceTests` | Future service-integration assertions. The four existing subclasses run them on every repository profile. Not written. |
| Security-enabled MVC test | Future AC-13 verification. Not the standalone MockMvc used by the RED class. |
| `V2RestControllersTests` | Assert V2 still calls `findOwners` and ignores `telephone`. |
| `OwnerRepository` and its three implementations | No change. |
| `OwnerRestControllerV2` | No change. |
| `Owner`, schema, dependencies, configuration | No change. |

## Data model and database impact

No schema, index, uniqueness, or mapping change.

The filter reads `Owner.telephone` (`@Column(name = "telephone")`). JDBC already selects `telephone` in `JdbcOwnerRepositoryImpl.findAll` and `findByLastName`. JPA and Spring Data load the same field. Duplicate numbers stay legal, and `equals` retains every match.

## Surname search preserved

These stay in place when `telephone` is absent or inactive:

- The same repository method as today: `findByLastName` when `lastName != null`, including an explicit empty string, and `findAll` when `lastName` is omitted.
- The same prefix wildcard, applied by each repository to the supplied value. No surname normalization is introduced.
- HTTP 200 with the surname matches, and HTTP 404 when that set is empty.
- HTTP 404 when the unfiltered list is empty.
- `AbstractClinicServiceTests.shouldFindOwnersByLastName`.
- `OwnerRestControllerV1Tests.testGetOwnersListSuccess` and `testGetOwnersListNotFound`.

Controller tests mock `ClinicService`. If `listOwners` stops calling `findOwnerByLastName` directly, those two tests may stub `findListedOwners` instead. Their expected status and owner ids stay the same.

## Verification inventory

Executed evidence and planned verification are different. The only executed tests are the four methods in `OwnerTelephoneSearchAcceptanceTests`. They use `MockMvcBuilders.standaloneSetup`, a mocked `ClinicService`, and the four-owner controller fixture. They are RED. They do not prove the service filter, a repository profile, security, or the ten-owner baseline.

Service integration means future assertions on `AbstractClinicServiceTests`, executed by `ClinicServiceSpringDataJpaTests` (`spring-data-jpa`, `hsqldb`), `ClinicServiceJpaTests` (`jpa`, `hsqldb`), `ClinicServiceHsqlJdbcTests` (`jdbc`, `hsqldb`), and `ClinicServiceH2JdbcTests` (`jdbc`, `h2`).

Controller assertions mean standalone MockMvc around `OwnerRestControllerV1`. They prove status and JSON for a stubbed service result.

Security-enabled MVC means a Spring MVC test whose filter chain and `@PreAuthorize` run. `src/test/resources/application.properties` sets `petclinic.security.enable=true`, which selects `BasicAuthenticationConfig` (`anyRequest().authenticated()`, HTTP Basic, and `@EnableMethodSecurity`). Build MockMvc from the web application context so those filters apply. Standalone MockMvc does not install that chain. `@WithMockUser` on the RED class does not prove AC-13.

Runtime verification means a future call against the running application and the seeded baseline. None has been recorded for this feature.

| Criterion | Executed now | Planned verification |
| --- | --- | --- |
| 1. `6085551749` returns HTTP 200 and id `{2}` | `exactTelephoneReturnsOnlyMatchingOwner` is RED. It expects HTTP 200, length 1, id 2, telephone `6085551749`. Actual length is 4. Four-owner fixture. Stubs `findAllOwners`. | Service integration: `findListedOwners(null, "6085551749")` has id set `{2}` and `telephoneActive == true` on all four profiles. Controller assertion remains the RED test, later pointed at `findListedOwners`. Baseline id set `{2}` is future runtime verification. |
| 2. `0000000000` returns HTTP 200, `application/json`, and `[]` | `unknownTelephoneReturnsEmptyOk` is RED. Actual length is 4. | Service integration: empty `owners` and `telephoneActive == true`. Controller assertion remains the RED test. |
| 3. `608-555-1749` matches the unfiltered id set | None. | Service integration: same ids as `findAllOwners`, `telephoneActive == false`. Controller assertion: HTTP 200 for that raw value, and no telephone-format HTTP 400. |
| 4. Trailing space and `608555174` are inactive | None. | Service integration: both raw values return the unfiltered id set and `telephoneActive == false`. |
| 5. `Davis` plus `6085551749` returns `{2}` | `lastNameAndTelephoneBothNarrowTheList` is RED. It stubs `findOwnerByLastName("Davis")` with ids 2 and 4 and expects length 1 and id 2. Actual length is 2. | Service integration: id set `{2}`, `telephoneActive == true`. |
| 6. `Davis` plus `6085553198` returns `{4}` | None. The Davis RED test covers Betty's number only. | Service integration: `findListedOwners("Davis", "6085553198")` has id set `{4}` and `telephoneActive == true` on all four profiles. |
| 7. `Davis` alone returns `{2, 4}` | None in this run. | Re-run `AbstractClinicServiceTests.shouldFindOwnersByLastName` and `OwnerRestControllerV1Tests.testGetOwnersListSuccess` with their current assertions. Add a service assertion that `findListedOwners("Davis", null)` and `findListedOwners("Davis", "abc")` return id set `{2, 4}` with `telephoneActive == false`. |
| 8. Unknown surname alone returns HTTP 404 | None in this run. | Re-run `OwnerRestControllerV1Tests.testGetOwnersListNotFound` with its current assertion. Service assertion: empty surname candidates and `telephoneActive == false`. |
| 9. Unknown surname plus `6085551749` returns HTTP 200 and `[]` | `activeTelephoneWithNoMatchReturnsEmptyOk` is RED. The request is `lastName=Nobody&telephone=6085551749`, not an empty surname. Actual status is 404. | Service integration: empty `owners` and `telephoneActive == true`. Controller assertion remains the RED test. |
| 10. Unknown surname plus `abc` returns HTTP 404 | None. | Service integration: empty surname candidates and `telephoneActive == false`. Controller: a stubbed inactive empty `OwnerListResult` returns HTTP 404. |
| 11. Two owners sharing one number are both returned | None. | Service integration: rollback insert of two owners; active search returns both ids. |
| 12. V2 ignores `telephone` | None. | `V2RestControllersTests`: page and `findOwners(String, Pageable)` call match the request without `telephone`. |
| 13. Non-`OWNER_ADMIN` status unchanged | Not proved. Standalone MockMvc does not enforce security. | Security-enabled MVC. First record the current rejection status of `GET /api/owners` for a caller who is not `OWNER_ADMIN`. Then call `GET /api/owners?telephone=6085551749` the same way. The statuses match. This reconciliation does not prescribe that status; it has not been measured. |
| 14. Create and update validation unchanged | None in this run. | Re-run `OwnerRestControllerV1Tests.shouldRejectInvalidTelephoneOnCreate`, `shouldRejectInvalidTelephoneOnUpdate`, and `ValidatorTests.shouldRejectInvalidTelephone`. No new test and no production validation edit. |

### Supplementary checks

Planned only. They are not acceptance criteria 15–18. They apply the approved inactive-telephone and supplied-surname rules.

| Check | Planned layer |
| --- | --- |
| Empty `telephone` | Service integration: `telephoneActive == false` and the same owners as the omitted-telephone call. Controller: same status as that call, including HTTP 404 when the inactive result is empty. |
| Whitespace-only `telephone` | Service integration: `telephoneActive == false` and the unfiltered candidate set. |
| Eleven digits | Service integration: `telephoneActive == false` and the unfiltered candidate set. |
| Explicit `lastName=` | Service integration on all four profiles: candidates come from `findByLastName("")`, with no surname normalization. With an active telephone, `telephoneActive == true` and the filter applies to those candidates. With an inactive telephone, the repository result is unchanged. |

## Accepted technical limitations

These limits are accepted for this implementation.

1. A telephone-only search loads every owner through `findAll`. `Owner.pets` is `FetchType.EAGER`, so pets for non-matching owners are loaded and then discarded.
2. Combined search still uses the surname prefix query first, then `equals` in memory. `owners.telephone` is not indexed, and no index will be added.
3. The H2 script declares `VARCHAR(10)` and runtime metadata has reported `VARCHAR(255)`. Equality uses the mapped string. This change does not choose a length or a migration.
4. The column is not unique. Every exact match is returned.
5. Surname prefix behavior, including database-specific `LIKE` case rules and the existing treatment of an empty surname argument, stays on the current repository queries.
6. Formatted numbers are not normalized. A value that is not ten raw digits does not filter. An `OWNER_ADMIN` caller therefore receives the broader current list. That usability and data-minimisation trade-off is accepted. Authorization is unchanged.
7. V2 does not accept `telephone` as a declared parameter, so a client query value stays ignored there.
8. Standalone controller tests mock `ClinicService`, so they do not prove the filter. The four service-profile tests do, once written.
9. Standalone MockMvc does not prove AC-13. Security-enabled MVC verification is still future work. The baseline rejection status is not yet recorded.
10. A generated telephone constraint is out of scope. Its HTTP status was not measured. The parameter stays unconstrained.
