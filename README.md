# Peppol AP Support

<!-- ph-badge-start -->
[![Sonatype Central](https://maven-badges.sml.io/sonatype-central/com.helger.peppol/peppol-ap-support-parent-pom/badge.svg)](https://maven-badges.sml.io/sonatype-central/com.helger.peppol/peppol-ap-support-parent-pom/)
[![javadoc](https://javadoc.io/badge2/com.helger.peppol/peppol-ap-support/javadoc.svg)](https://javadoc.io/doc/com.helger.peppol/peppol-ap-support)

> If this project saved you some time or made your day a little easier, a star would mean a lot — it helps others find it too.
<!-- ph-badge-end -->

Contains some general supporting functionality for Access Points.
This is a utility component for phase4 common Access Point implementation components. It will grow over time.

Peppol AP Support is part of my Peppol solution stack. See https://github.com/phax/peppol for other components and libraries in that area.

This library uses Java 17 as the baseline.

It is licensed under the Apache 2.0 license.

It consists of the following submodules:
* peppol-ap-support-bom - the Bill of Materials (BOM) with the managed versions of all artifacts of this project (since v2.4.2)
* peppol-ap-support
* peppol-reporting-support

# peppol-ap-support

Contains a Business Card cache, that makes sure Business Card of a Peppol Participant are locally cached and not always queried remotely.

# peppol-reporting-support

The Peppol Reporting support library offers simple ways to validate, store and send Peppol TSR and EUSR reports.
It support different backends based on the `IPeppolReportStorage` interface.
Custom forms of this interface may be created and used.

Since v3.0.0 all contained backends also implement the `IPeppolReportStorageReader` interface to read the stored data back.
It lists the reports and the sending reports per period and report type (newest first) and reads a single one by its ID.
The `forEach...` methods hand out the entries one after the other (either the metadata only or the full data including the payload), so that not all entries need to be kept in memory.
The IDs are backend specific and must be treated as opaque strings.

Since v3.0.0 all contained backends accept reports and sending reports of at least 100 MB.
Payloads with a UTF-8 representation of at least 1 MiB are stored GZip compressed (a TSR compresses by a factor of about 60), smaller payloads are stored as is.
Each entry carries an indicator of its payload encoding (`plain` or `gzip`, see `EPeppolReportPayloadEncoding`), so that entries stored by older versions are still read correctly.
The readers decompress transparently.
The threshold can be changed per backend with `setCompressionThresholdBytes (long)` (0 means that every payload is compressed).
If a payload is still too large for the backend after compression, storing fails (`EPeppolReportStoringState.STORAGE_FAILED`) and the reason is logged.

## MongoDB backend

Allows to store data in collections `peppol-reports` and `peppol-reporting-sending-reports`.
You may either use the same database as you use for Peppol Reporting (see the [peppol-reporting](https://github.com/phax/peppol-reporting) project) or define explicit parameters.
The IDs used for reading are the hex representations of the MongoDB `_id` values.
Compressed payloads are stored as BSON binary in the `payload` field, and the field `payloadencoding` contains the encoding (documents without it are not compressed).
A document must not exceed the MongoDB limit of 16 MB, which applies to the compressed payload.

## SQL backend

For Peppol Report storage SQL backend supports the following configuration properties:
* **`peppol.report.jdbc.database-type`**: the SQL database type to operate on. Currently supported are `postgresql`, `mysql`, `sqlserver`, `db2` and `oracle`.
  The value is case-insensitive.
* **`peppol.report.jdbc.driver`**: contains the fully qualified class name of the JDBC driver to be used.
  E.g. `org.postgresql.Driver` for PostgreSQL, 
  `com.mysql.cj.jdbc.Driver` for MySQL, 
  `com.microsoft.sqlserver.jdbc.SQLServerDriver` for SQL Server, 
  `com.ibm.db2.jcc.DB2Driver` for DB2 or 
  `oracle.jdbc.OracleDriver` for Oracle
* **`peppol.report.jdbc.url`**: contains the full JDBC connection URL to connect to the database
* **`peppol.report.jdbc.user`** (optional): the database username to use
* **`peppol.report.jdbc.password`** (optional): the database password to use
* **`peppol.report.jdbc.schema`** (optional): the database schema to use
* **`peppol.report.jdbc.execution-time-warning.enabled`** (optional):  if `true` enables warning logging if an SQL command takes too long to execute.
  Defaults to `true`.
* **`peppol.report.jdbc.execution-time-warning.ms`** (optional): the number of milliseconds after the which an SQL execution will trigger an execution time warning.
  Defaults to `1000` which is one second.
* **`peppol.report.jdbc.debug.connections`** (optional):  if `true` enables logging of SQL connection handling. Defaults to `false`.
* **`peppol.report.jdbc.debug.transactions`** (optional): if `true` enables logging of SQL transactions. Defaults to `false`. 
* **`peppol.report.jdbc.debug.sql`** (optional): if `true` enables logging of SQL statements. Defaults to `false`.

Database change management is done with the Open Source version of Flyway.
All the Flyway DDL scripts are available in the folder https://github.com/phax/peppol-ap-support/tree/main/peppol-reporting-support/src/main/resources/db

Since v3.0.0 the tables `peppol_report` and `peppol_sending_report` have a generated primary key column `id` (Flyway migration `V3`), which is used as the ID for reading.
The same migration adds the column `repencoding` with the payload encoding (existing rows get `plain`); compressed payloads are stored Base64 encoded in the existing text columns.
It also changes the payload columns to `LONGTEXT` on MySQL and to `clob(1G)` on DB2 (a `clob` without length is limited to 1 MB).

Since v3.0.0 the MySQL tables use the character set `utf8mb4` with its default collation (Flyway migration `V4`, MySQL only), so that they match other tables in the same database.
Create a new MySQL / MariaDB database with the same character set, so that all tables in it share the default collation of `utf8mb4`:

```sql
CREATE DATABASE `peppol-report` DEFAULT CHARACTER SET utf8mb4;
```

Note for MySQL: the server setting `max_allowed_packet` (64 MB by default in MySQL 8) limits the size of a single statement, and therefore the size of a stored (compressed and Base64 encoded) payload.

It can be configured as followed:
* **`peppol.report.flyway.enabled`**: `true` if Flyway should be enabled, `false` if not. Defaults to `true`.
* **`peppol.report.flyway.jdbc.url`** (optional): allows a specific JDBC URL for usage with Flyway. If none is provided, the value of `peppol.report.jdbc.url` is used instead.
* **`peppol.report.flyway.jdbc.user`** (optional): allows a specific JDBC username for usage with Flyway. If none is provided, the value of `peppol.report.jdbc.user` is used instead.
* **`peppol.report.flyway.jdbc.password`** (optional): allows a specific JDBC password for usage with Flyway. If none is provided, the value of `peppol.report.jdbc.password` is used instead.
* **`peppol.report.flyway.jdbc.schema-create`** (optional): `true` if the DB schema as defined in `peppol.report.jdbc.schema` should be automatically created by Flyway. Defaults to `false`.
* **`peppol.report.flyway.baseline.version`** (optional): the Flyway baseline version to use. Defaults to `0`.
* **`peppol.report.flyway.history-table`** (since v2.1.3; optional): the name of the Flyway history table. Defaults to `flyway_schema_history`.
* **`peppol.report.flyway.debug-mode`** (since v2.1.3; optional): `true` to enable Flyway debug mode. Defaults to `false`.
* **`peppol.report.flyway.repair-mode`** (since v2.1.3; optional): `true` to enable Flyway repair mode. Defaults to `false`.

## File backend

Allows to store Peppol Reports as well as Peppol Reporting Sending reports on disk, in a customizable folder structure.
All information are stored in a custom XML format. 
The IDs used for reading are the file paths relative to the base directory.
Compressed payloads are stored Base64 encoded, and the payload element (`ReportXML` or `SendingReport`) has the attribute `encoding="gzip"`.
Reading parses all files below the base directory, so the file backend is meant for small amounts of data only.

# Maven usage

Add the following to your `pom.xml` to use the artifacts, replacing `x.y.z` with the effective version:

```xml
<dependency>
  <groupId>com.helger.peppol</groupId>
  <artifactId>peppol-ap-support</artifactId>
  <version>x.y.z</version>
</dependency>
<dependency>
  <groupId>com.helger.peppol</groupId>
  <artifactId>peppol-reporting-support</artifactId>
  <version>x.y.z</version>
</dependency>
```

Alternatively use the following code in your `dependencyManagement` section to use it as a BOM:

```xml
<dependency>
  <groupId>com.helger.peppol</groupId>
  <artifactId>peppol-ap-support-bom</artifactId>
  <version>x.y.z</version>
  <type>pom</type>
  <scope>import</scope>
</dependency>
```

Note: prior to v2.4.2 there was no dedicated BOM and `peppol-ap-support-parent-pom` had to be imported instead, which also carries the build configuration of this project.

# Migration

## Migrating from v2.x to v3.0.0

* Update to at least ph-commons 12.9.2 and ph-db 8.5.5.
* `IPeppolReportStorage.storePeppolReport` and `storePeppolReportingSendingReport` return the storage specific ID of the new entry or `null` instead of `ESuccess`.
  Callers replace `isSuccess ()` with a `!= null` check.
  Own implementations of `IPeppolReportStorage` return the ID of the stored entry, or `null` if storing failed, instead of throwing an exception.
* `PeppolReportingSupport.validateAndStorePeppolTSR10` and `validateAndStorePeppolEUSR11` return a `PeppolReportStoringResult` instead of `ESuccess`.
  It still implements `ISuccessIndicator`: `isSuccess ()` is only `true` if the report is valid and was stored.
  Use `isStored ()` or `getState ()` to tell an invalid stored report and a storage failure apart.
* `PeppolReportingSupport.sendPeppolReport` returns a `PeppolReportSendingResult` instead of `ESuccess`.
  It still implements `ISuccessIndicator`: `isSuccess ()` is only `true` if the report was sent and the sending report was stored.
  If `isSent ()` is `true`, the report must not be sent again, even if storing the sending report failed.
* `PeppolReportStorageSQL` and `PeppolReportStorageMongoDB` no longer throw an `IllegalStateException` if storing fails, but return `null`.
  Code that catches the exception checks the return value instead.
* SQL backend: the Flyway migrations `V3` (all database types) and `V4` (MySQL only) are applied automatically on startup, if Flyway is enabled.
  If Flyway is disabled, apply the scripts of your database type manually.
* File backend: `PeppolReportData` and `PeppolReportSendingReportData` now write the report month as element `ReportMonth`.

# News and noteworthy

v3.0.0 - work in progress
* Requires at least ph-commons 12.9.2
* The version was changed from v2.6.0 to v3.0.0 because of the incompatible changes
* All backends now accept reports and sending reports of at least 100 MB: payloads of at least 1 MiB (UTF-8) are stored GZip compressed, smaller ones as is.
  The readers decompress transparently, and entries stored by older versions are still read.
  See [#9](https://github.com/phax/peppol-ap-support/issues/9)
* Added the new enum `EPeppolReportPayloadEncoding` and the new class `PeppolReportPayloadHelper`
* Added `setCompressionThresholdBytes (long)` to `PeppolReportStorageSQL`, `PeppolReportStorageMongoDB` and `PeppolReportStorageFileXML`
* Added `getAsMicroElement (String, String, long)` with a compression threshold to `PeppolReportData` and `PeppolReportSendingReportData`
* (MongoDB) A document exceeding the BSON size limit is now reported as a storage failure instead of throwing a `BsonMaximumSizeExceededException`
* (SQL) The Flyway migration `V3` also adds the column `repencoding` to both tables, changes the payload columns to `LONGTEXT` on MySQL and to `clob(1G)` on DB2
* (SQL) The new Flyway migration `V4` (MySQL only) converts the tables `peppol_report` and `peppol_sending_report` to the character set `utf8mb4` with its default collation, to avoid collation mismatches with other tables in the same database.
  See [#10](https://github.com/phax/peppol-ap-support/issues/10)
* (SQL) Added empty Flyway migrations, so that all database types use the same migration version numbers: `V2` for DB2, Oracle and SQL Server, `V4` for all databases except MySQL
* Requires ph-db 8.5.5
* Incompatible: `IPeppolReportStorage.storePeppolReport` and `storePeppolReportingSendingReport` now return the storage specific ID of the new entry (the same ID as used by `IPeppolReportStorageReader`) or `null` if storing failed, instead of `ESuccess`.
  See [#8](https://github.com/phax/peppol-ap-support/issues/8)
* Incompatible: `PeppolReportingSupport.validateAndStorePeppolTSR10` and `validateAndStorePeppolEUSR11` now return a `PeppolReportStoringResult` instead of `ESuccess`.
  It contains the new enum `EPeppolReportStoringState` (`VALID_STORED`, `INVALID_STORED`, `SERIALISATION_FAILED`, `STORAGE_FAILED`) and the ID of the stored report.
  See [#8](https://github.com/phax/peppol-ap-support/issues/8)
* Incompatible: `PeppolReportingSupport.sendPeppolReport` now returns a `PeppolReportSendingResult` instead of `ESuccess`.
  It contains the new enum `EPeppolReportSendingState` (`SENT_STORED`, `SENDING_FAILED`, `SENT_STORAGE_FAILED`) and the ID of the stored sending report.
  A report in state `SENT_STORAGE_FAILED` was handed over and must not be sent again.
  See [#8](https://github.com/phax/peppol-ap-support/issues/8)
* Fixed the XML representation of `PeppolReportData` and `PeppolReportSendingReportData` (used by `PeppolReportStorageFileXML`): the report month is now written as `ReportMonth` instead of a second `ReportType` element.
  See [#6](https://github.com/phax/peppol-ap-support/issues/6)
* `PeppolReportStorageSQL` and `PeppolReportStorageMongoDB` now report a failure via the return value (`null`, see below) instead of throwing an `IllegalStateException` if storing fails.
  `PeppolReportStorageMongoDB` also converts a `MongoException` on insert into a failure.
  See [#7](https://github.com/phax/peppol-ap-support/issues/7)
* Added the new interface `IPeppolReportStorageReader` to list, iterate (`forEach...` without keeping all entries in memory) and read the stored Peppol Reports and Sending Reports.
  It is implemented by `PeppolReportStorageSQL`, `PeppolReportStorageMongoDB` and `PeppolReportStorageFileXML`.
  See [#5](https://github.com/phax/peppol-ap-support/issues/5)
* Added the new domain classes `PeppolReportInfo` and `PeppolReportSendingReportInfo` with the metadata of a stored entry
* (SQL) Added the Flyway migration `V3` for all database types that adds the generated primary key column `id` to the tables `peppol_report` and `peppol_sending_report`.
  Existing rows get a value assigned
* Added the new class `CPeppolApSupportVersion` in `peppol-ap-support` with the constants `BUILD_VERSION` and `BUILD_TIMESTAMP`, read from the build-time generated `peppol-ap-support-version.properties`
* `MLRSupportCache` and `MLSSupportCache` can now be used from multiple threads at the same time: the internal cache is guarded by a read-write lock
* `IPeppolReportSenderCallback` now extends `ICallback`
* The public classes now declare their thread-safety with `@ThreadSafe` or `@NotThreadSafe`
* The build now runs the forbidden-apis check on all modules
* Added a migration section for v3.0.0 to this README

v2.5.0 - 2026-11-28
* Updated to peppol-reporting 5.0.0
* `PeppolReportMongoDBHandler.createPeppolReportingConfigured (IConfig)` now throws the checked `PeppolReportingBackendException` if the required configuration properties are not present.
  This is incompatible for callers, which need to handle or declare the exception

v2.4.2 - 2026-11-15
* Added the new submodule `peppol-ap-support-bom` as a Maven BOM (Bill of Materials) for all peppol-ap-support artifacts.
  Use it instead of `peppol-ap-support-parent-pom` when importing the managed versions

v2.4.1 - 2026-10-22
* Requires ph-commons 12.5.2
* Added `PeppolReportingSupport.setLogHandler (ILogHandler)` to redirect the warnings and errors in one go.
  It replaces the two separate handler members; `setWarningHandler (Consumer)` and `setErrorHandler (BiConsumer)` are deprecated

v2.4.0 - 2026-09-23
* Updated to peppol-commons 13.0.0

v2.3.0 - 2026-09-06
* Note that `peppol-commons` no longer depends on `ph-bc` and therefore no longer pulls in Bouncy Castle transitively.
  If you need to read the `BCFKS` trust stores, you need to add `ph-bc` (or Bouncy Castle) to your project explicitly.
* Added a GitHub Actions build workflow that runs the unit tests against PostgreSQL, MySQL, SQL Server, DB2 and Oracle
* Enabled the DB2 and Oracle unit test databases in `unittest-db-docker-compose.yml` and added the DB2 setup documentation in `docs/db2.md`

v2.2.1 - 2026-07-20
* Added IBM DB2 support as a new SQL backend database type. See [#3](https://github.com/phax/peppol-ap-support/pull/3) - thx @dmaus2018
* Added Oracle support as a new SQL backend database type. See [#4](https://github.com/phax/peppol-ap-support/pull/4)

v2.2.0 - 2026-07-17
* Updated to ph-schematron v10.x
* Removed OSGI bundling

v2.1.3 - 2026-04-12
* Updated to ph-db 8.2.0, using the new shared `FlywayMigrationRunner` from `ph-db-flyway`

v2.1.2 - 2026-03-28
* Added SQL Server support as a new SQL backend database type
* Added SQL Server Flyway migration scripts

v2.1.1 - 2026-02-11
* Fixed the column type for the reports in MySQL to `MEDIUMTEXT` to be able to store 16MB. See [#1](https://github.com/phax/peppol-ap-support/issues/1)

v2.1.0 - 2025-11-16
* Updated to ph-commons 12.1.0
* Using JSpecify annotations

v2.0.2 - 2025-10-27
* Enforcing the usage of DNS NAPTR lookup - no more configuration possible

v2.0.1 - 2025-09-19
* (SQL) Updated to ph-db 8.0.1

v2.0.0 - 2025-08-27
* Requires Java 17 as the minimum version
* Updated to ph-commons 12.0.0
* (SQL) Updated to Flyway 11.x

v1.0.2 - 2025-05-11
* Updated to peppol-commons 10.3.2
* Added new class `MLRSupportCache` to check if business document senders support MLR document type or not
* Added new class `MLSSupportCache` to check if business document senders support MLS document type or not

v1.0.1 - 2025-04-12
* Make sure, the created timestamps only use millisecond precision

v1.0.0 - 2025-04-12
* Initial version extracted from peppol-commons module as submodule peppol-ap-support
* The initial package is now `com.helper.peppol.apsupport` to clearly differentiate from the old one

---

My personal [Coding Styleguide](https://github.com/phax/meta/blob/master/CodingStyleguide.md) |
It is appreciated if you star the GitHub project if you like it.
