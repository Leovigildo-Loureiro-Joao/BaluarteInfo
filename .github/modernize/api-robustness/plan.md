# Modernization Plan: Java API Robustness

**Project**: BaluarteInfo API (`api/`)

## Repository and Test Inspection — First Gate

Before changing code, inspect the API controllers, services, repositories, DTOs,
security configuration, application properties, and existing tests. Confirm each
requested concern against the current implementation and modify only verified
gaps. Preserve endpoint contracts and behavior unless the request explicitly
requires a safer boundary.

The initial inspection confirms a Java 25 / Spring Boot 4.1.2 Maven application,
with validation, Actuator, JPA, Mail, and Cloudinary dependencies. Ten test
classes are present. The baseline `mvnw test -q` run completed with 47 tests,
5 failures, and 27 errors. The captured output includes an H2 schema
initialization error and missing service beans in test contexts. Treat these as
pre-existing baseline findings: compare subsequent results against this baseline
and do not broaden robustness work to unrelated test repairs.

## Technical Framework

- **Language**: Java 25
- **Framework**: Spring Boot 4.1.2
- **Build Tool**: Maven
- **Database**: PostgreSQL at runtime; H2 in tests
- **Key Dependencies**: Spring MVC, Spring Data JPA, Jakarta validation,
  Spring Security, Actuator, Spring Mail, Cloudinary

## Overview

Improve the API's resilience and predictable boundary behavior while keeping
existing routes, authorization, payloads, and business behavior stable. Work is
limited to verified gaps in error handling, request validation, pagination,
transactional writes, query behavior, logging, operational probes, outbound
timeouts, and startup checks. Add or update focused tests for changed behavior.

## Verified Starting Points and Scope Decisions

- Validation is on the Maven classpath, but no `javax.validation` imports were
  found. Treat this as a request to verify and complete Jakarta-based validation
  wiring/constraints, not as evidence for a blanket namespace migration.
- `UserController` returns `userService.findAll()` for one endpoint, while
  `PageRequest` is already used elsewhere. Review endpoint exposure and bounds
  before changing pagination.
- Transaction annotations already exist in `SessionService`; add transaction
  boundaries only to verified multi-write flows that lack them.
- Actuator is present, health is the only exposed endpoint, and probe support
  is enabled in the inspected properties. Health details are configured as
  `always`; verify exposure and access policy before changing them.
- SMTP connection/read/write timeouts are already configured to 5 seconds.
  Avoid duplicating them; verify effective configuration per profile and inspect
  Cloudinary call paths for missing timeouts.
- Lazy initialization is disabled and Hibernate schema validation is configured.
  Treat eager startup validation as an audit-and-complete requirement, not an
  assumption that all startup checks are absent.
- No specific N+1 query was confirmed during the initial scan. Optimize only
  concrete query paths, retaining response shape and ordering.
- The initial Maven suite has baseline failures noted above. Targeted tests for
  changed behavior must pass; run the full suite afterward and report any
  unchanged baseline failures separately.

## Migration Impact Summary

| Area | Current state | Intended outcome |
|---|---|---|
| API boundaries | Existing controllers and security handlers | Safe errors and validated inputs |
| Data access | Mixed paging and existing transactions | Bounded lists and atomic writes |
| Operations | Health/probes configured; details always shown | Safe probes and actuator access |
| Integrations | SMTP timeouts present; Cloudinary is used | Bounded outbound waits |

## Execution and Validation Approach

1. Use the inspection gate above to verify support for each change before
   implementation; preserve current behavior and document unsupported findings.
2. Implement the confirmed robustness gaps in small, ordered changes with
   focused controller, service, repository, or configuration tests.
3. Check validation responses, public error payloads, page-size limits,
   transaction rollback behavior, query counts where an N+1 is confirmed,
   health/readiness/liveness access, and bounded outbound-call behavior as
   applicable to the verified changes.
4. Run relevant focused tests, then `mvnw test` and a Maven build. Compare the
   full-suite result with the captured baseline; distinguish existing failures
   from regressions and report any unresolved baseline issues.
5. Run the dependency CVE scan/remediation task after the code changes, with
   any dependency changes limited to verified vulnerabilities and a minimum
   patched version.

## Constraints

- Do not perform a broad rewrite, change API contracts, expose stack traces or
  secrets, or alter authorization semantics.
- Do not add pagination, transaction, fetch, timeout, or startup mechanisms
  where equivalent behavior is already correct.
- Do not introduce new infrastructure, Azure migration, or deployment work.
- If an issue is not supported by source/configuration evidence, document it as
  unconfirmed and make no speculative change.
