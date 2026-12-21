# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

Peppol AP Support is a Java utility library for Peppol Access Point implementations, part of the broader [Peppol solution stack](https://github.com/phax/peppol). Licensed under Apache 2.0, Java 17 baseline.

Maven modules:
- **peppol-ap-support-bom** — Bill of Materials with the managed versions of all artifacts of this project; keep it in sync when adding a module
- **peppol-ap-support** — Business Card cache (`BusinessCardCache`), document type support caches (`MLRSupportCache`, `MLSSupportCache`)
- **peppol-reporting-support** — Validation, storage, reading and sending of Peppol TSR/EUSR reports with pluggable backends via `IPeppolReportStorage` / `IPeppolReportStorageReader`: file-based XML (`file/`), MongoDB (`mongodb/`), SQL with Flyway migrations (`sql/`)

## Build Commands

```bash
# Full build with tests (requires databases running)
mvn install

# Start local databases for tests
docker compose -f unittest-db-docker-compose.yml up

# Build without tests
mvn install -DskipTests

# Run a single test class
mvn -pl peppol-reporting-support test -Dtest=PeppolReportStorageSQLTest

# Run a single test method
mvn -pl peppol-reporting-support test -Dtest=PeppolReportStorageSQLTest#testMethodName
```

The root POM activates the `forbiddenapis` plugin (with the `ph-forbidden-apis` signatures) for all modules, main and test code: e.g. `System.out` or `YearMonth.now ()` without a clock fail the build.

## Test Database Requirements

Tests require MongoDB 6.0, PostgreSQL, and MySQL 8.0. Use the provided `unittest-db-docker-compose.yml` or start them manually. Expected credentials:
- **PostgreSQL**: user=peppol, password=peppol, database=peppol-report, port=5432
- **MySQL**: user=peppol, password=peppol, database=peppol-report, port=3306
- **MongoDB**: no auth, port=27017

## Runtime version

The library version is available at runtime via `com.helger.peppol.apsupport.CPeppolApSupportVersion.BUILD_VERSION` (and `BUILD_TIMESTAMP`), read via ph-commons `BuildVersionInfo` from `peppol-ap-support/src/main/resources/peppol-ap-support-version.properties`, which Maven filters (`${project.version}`, `${maven.build.timestamp}`). The `peppol-ap-support` POM filters `*.properties` resources only - do not add other `.properties` files there containing `${...}` that must stay literal.

## Architecture

### peppol-reporting-support storage backends

All backends implement `IPeppolReportStorage` (write) and `IPeppolReportStorageReader` (streaming `forEach...` per period and report type as the primitive - the `getAll...` methods are interface defaults on top of them - and read one by an opaque backend specific ID: SQL `id` column, MongoDB `_id` hex, file path relative to the base directory). The `store...` methods return the new entry's ID in that same format (SQL via ph-db's `insertOrUpdateAndGetGeneratedKey` with the key column name `id`, MongoDB via `InsertOneResult`). Storage failures are reported as `null` / `ESuccess.FAILURE`, never as exceptions. Payloads with a UTF-8 size of at least the compression threshold (default 1 MiB, `PeppolReportPayloadHelper`, `setCompressionThresholdBytes` per backend) are stored GZip compressed - SQL as Base64 in the text column with the encoding in column `repencoding`, MongoDB as BSON binary with field `payloadencoding`, file as Base64 with attribute `encoding="gzip"`; a missing indicator means `plain` (entries stored before 3.0.0). Every backend must accept reports of at least 100 MB (`TestHelper.runLargeCases`). `PeppolReportingSupport` returns `PeppolReportStoringResult` / `PeppolReportSendingResult` with a state enum that tells the failure causes apart (final invalid report vs. retryable storage failure vs. sent-but-not-stored). The SQL backend uses Flyway for schema management with DDL scripts in `src/main/resources/db/peppol-report-<dbtype>/` (postgresql, mysql, sqlserver, db2, oracle); a schema change needs a new migration for every database type. The version numbers are kept consistent: every database type has every version, and a database type with nothing to change gets an intentionally empty migration (only the licence header and a comment saying why it is empty), like `V2` (DB2, Oracle, SQL Server) and `V4` (all but MySQL). Every new MySQL table is created with `ENGINE=InnoDB DEFAULT CHARSET=utf8mb4` and no explicit collation (`V4` converts the existing tables). SQL configuration is properties-driven (see README for `peppol.report.jdbc.*` and `peppol.report.flyway.*` properties).

### Key dependencies

- `com.helger.commons` (ph-commons) — collection types (`ICommonsList`, `CommonsArrayList`), utilities
- `com.helger.peppol` (peppol-commons) — Peppol domain types, SMP client
- `com.helger.peppol` (peppol-reporting) — TSR/EUSR marshalling and validation
- Flyway — SQL schema migrations
- OSGi bundle packaging via maven-bundle-plugin

### Package structure

- `com.helger.peppol.apsupport` — AP support caches
- `com.helger.peppol.reportingsupport` — Core reporting interfaces and `PeppolReportingSupport`
- `com.helger.peppol.reportingsupport.domain` — Data model classes
- `com.helger.peppol.reportingsupport.file` — File/XML storage backend
- `com.helger.peppol.reportingsupport.mongodb` — MongoDB storage backend
- `com.helger.peppol.reportingsupport.sql` — SQL storage backend (PostgreSQL/MySQL)
