# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/)
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## Unreleased

## [2.5.2] - 2026-12-23

### Changed
- Updated dependencies, which fixes their known vulnerabilities: postgresql 42.7.15, jsoup 1.24.1, log4j-to-slf4j 2.26.1, and Saxon-HE 12.10, which no longer brings httpclient5; `central-publishing-maven-plugin` 0.12.0, which builds a bundle that Central accepts under Maven 3.10.

## [2.5.1] - 2026-12-23

### Added
- CI: each `v*` tag gets a GitHub release with its changelog section, through the shared Github-Release template
- CI: a `Build` job, with a cache keyed on `pom.xml`, passes its local Maven repository to the later jobs, against Maven Central's rate limit (HANDBOOK, Build and test)

### Changed
- CI runs every test class without Docker; the tests tagged `docker` have a matrix job that is off until the runners have Docker (HANDBOOK, Build and test).
- The compiler builds with `release` 17, which limits the JDK API to Java 17 on any JDK; `JSONRecordTest` compiles on Java 17.
- `bump-version.sh` also moves `main` to the release (RELEASE.md).

### Fixed
- 2.5.1 is the first 2.5 release on Maven Central: 2.5.0 is only a GitHub release.

## [2.5.0] - 2026-12-23

### Added
- `Record.getValues(String)` gives the elements of a reference's result as `NaturalValue`s, each a lexical form with its XSD datatype, where an XPath atomic result, such as `count(*)`, has the XSD datatype of its XPath type and an XML node is an `xsd:string`; `JSONRecord` evaluates the JSONPath with a configuration of its own, so that JsonPath's global defaults do not apply. `Record.iterate(String)` gives a query's results with their nodes, a record each in JSON and XML, on which further queries are evaluated.
- `RemoteFileAccess(location, contentType, encoding, compression)` reads a remote file in another encoding or compressed; `VirtualAccess.of(bytes, encoding)` gives bytes in another encoding, such as a message, in UTF-8.
- `RDFExport` writes RDF quads to an `Export` in any serialization that Jena writes and in any character encoding, and flushes what N-Triples and N-Quads have written; a serialization without graphs refuses a quad in a named graph, a character that the encoding can't represent fails the write, and a second `close()` does nothing.
- `FileExport` writes tar, tar.gz and tar.xz archives, with entry names of any length, closed once however often `close()` is called, and names the entry of an archive after the file when no name is given, so `dump.nq.zip` holds `dump.nq`; `FileExport.entryName` gives that name for an archive written elsewhere first.
- `CSVWConfigurationBuilder.withStrictRowLength(true)` makes a row whose field count differs from the header's an `UnequalHeaderRowLengthException`, after which the iterator reads on, as RFC 4180 has every line contain the same number of fields; by default such a row is still read, a missing field as null.
- Unbounded message sources: `MessageAccess` gives a `MessageStream` of messages, each a document of its own, with `KafkaMessageAccess` for a Kafka topic and `WebSocketMessageAccess` for a WebSocket.
- `bump-version.sh` stops on a `-SNAPSHOT` dependency.

### Changed
- Added a dependency on kafka-clients 4.4.0 for `KafkaMessageAccess`, and on Testcontainers' Kafka module for its test; Testcontainers is 1.21.4, which also reaches Docker Engine 29.
- Maven Central deployments are named after the artifact and its version, such as `dataio 2.5.0`.
- HANDBOOK: the agent request contract follows the software-handbook contract of 2026-12-14.
- `LocalAccessTest` runs on JUnit 5, so it runs at all; its Windows cases compare the file with the access's content as they are, and it holds its own helpers (`LocalAccessTestCore` is removed).
- `CSVWIteratorTest` reads the UTF-16BE file with either the configuration or the access decoding it, and `TestCore` finds its resource files also on Windows.
- Shell scripts keep LF line endings (`.gitattributes`).
- `RDBAccess` gives doubles, dateTimes and booleans in one lexical form per value (XML Schema 1.1), whatever form the database driver gives: `20.0`, `1.65`, `2009-10-10T12:12:22` and `false` where drivers give `20` or `2.0E1`, `2009-10-10 12:12:22.0`, and `0` or `f`, and a dateTime's offset with its minutes, `+01:00`. This is the form RML-IO-Registry's cases expect; a canonical form is left to the engine.
- A reference names a CSV file's column exactly. In an SQL result, `CSVRecord`'s `get` and `getDataType` also find the column in upper or lower case, as databases fold unquoted names, so a PostgreSQL column (folded to lower case) has its value and datatype when the mapping names it in upper case; the column with the exact name comes first, whatever the default locale.
- An empty XML element is the value `""`; only a missing node gives no value, as RML-IO-Registry's XPath text has it.
- A JSON number with an exponent and without fraction, such as `1e3`, is an integer (`1000`, an `xsd:integer`) when its value is integral and below 10^21, as RML-IO-Registry types a JSON number by its fraction.

### Fixed
- PostgreSQL `smallint` (`int2`) columns are `xsd:integer` and `timestamptz` columns `xsd:dateTime`, in UTC whatever the JVM's time zone (`RDBAccess` sets the session's time zone).
- `RDBAccess`'s XML results leave out a NULL column, where they threw, and give the lexical forms, the hex form of binary data and the column labels of its CSV results.
- A JSON number whose exponent is beyond `BigDecimal`'s range stays an `xsd:double`.
- `CSVWSourceIterator` counts a row that the strict row length rejects, so the rows after it keep their index.
- `FileExport` closes its file when the compression can't be opened.
- `LocalFileAccess` gives a file in another encoding than UTF-8, such as UTF-16, in UTF-8; a CSV file's encoding goes to either the access or the CSVW configuration, which decodes the access's stream.
- A JSONPath reference that starts with `$` or `[` and contains a space, such as `$['Country Code']`, is kept as is.
- A remote file is read through its redirects, also from http to https, such as a w3id.org IRI's; a redirect to another scheme or from https to http is refused, and the request headers go to the original host only.

## [2.4.2] - 2026-10-12

### Changed
- Updated dependency on opencsv to 5.12.0, with its own commons-lang3 (3.18.0); `commons-validator` 1.11.0 is declared over odfdom's 1.7. Consumers get commons-beanutils 1.11.0 and commons-lang3 3.18.0 (CVE-2025-48734, CVE-2025-48924).

## [2.4.1] - 2026-10-08

### Changed
- Release tooling: `RELEASE.md` documents the steps; `bump-version.sh` checks the version format, commits, tags, pushes and moves to the next patch `-SNAPSHOT`; CI checks the Javadoc.

### Fixed
- A JSONPath reference written as a bracket expression containing spaces, such as `["key 2"]["key 3"]`, resolves ([rmlmapper-java#250](https://github.com/RMLio/rmlmapper-java/issues/250)).

## [2.4.0] - 2026-08-10

### Added
- Support for resetting a `SourceIterator` to be reused on other sources, see the README.

### Fixed
- `JSONSourceIterator` no longer constructs an `ObjectMapper` for every record it reads.

## [2.3.0] - 2026-07-07

### Added
- Enable configuration of namespaces for xpath iterator
- Add old constructor to XMLSourceIterator again

## [2.2.0] - 2025-12-10

### Added
- Websocket access class and tests

### Fixed
- Added CSVRecordTest, JSONRecordTest and XMLRecordTest to GitLab CI.
- Oracle JDBC driver fix: switch to LTS version 21 and include xdb library (Fixes https://github.com/RMLio/rmlmapper-java/issues/266)
- Update Microsoft SQL Server JDBC driver to 13.2.1.jre11 to avoid vulnerability. 

## [2.1.5] - 2025-10-01

### Fixed
- Address some vulnerabilities by following dependency updates:
- Jena/Fuseki to 5.2.0
- excel-streaming-reader to 5.1.1
- jsurfer-jackson to 1.6.5
- mysql-connector-j to 9.4.0
- snowflake-jdbc to 3.23.1

## [2.1.4] - 2025-09-30

### Fixed
- XMLRecord: empty value is not marked empty.

### Added
- Tests for `CSVRecord` and `XMLRecord`

## [2.1.3] - 2025-09-10

### Changed
- CSVWConfiguration: keep `nulls` in a `Collection` instead of a `List`.

## [2.1.2] - 2025-08-28

### Fixed
- Fix JSONPath iteration and referencing, introduced in release 2.1.0

## [2.1.1] - 2025-08-27

### Fixed
- Use Maven Central Portal for publishing new releases.

## [2.1.0] - 2025-08-27

### Added
- Support for getting data from HTTP servers, with optional Solid authentication. At the moment only HTTP/1 works
- Compression to access; TO DO: tar archives don't work yet.
- A parameter `nulls` in the constructor of `CSVSourceIterator` to define null values for CSV fields.
- A method `getIndex` in `CSVWSourceIterator` to know the current record number.

## [2.0.3] - 2025-01-30

### Fixed
- Update Javadoc

## [2.0.2] - 2025-01-30

### Changed
- Explicitly declare checked exceptions instead of generic `Exception`.

## [2.0.1] - 2025-01-22

### Fixed
- Upgrade snowflake-jdbc to 3.21.0 to fix security CVEs.

## [2.0.0] - 2025-01-09

### Fixed
- Updated excel-streaming-reader to 5.0.2
- Updated fuseki to 5.0.0
- Updated json-path to 2.9.0
- Updated junit to 5.10.2
- Updated log4j-to-slf4j 2.23.1
- Updated mssql-jdbc to 12.6.3.jre11
- Updated mysql-connector-j to 9.0.0
- Updated ojdbc11 to 23.4.0.24.05
- Updated opencsv to 5.9
- Updated postgresql to 42.7.3
- Updated rxjava to 3.1.8
- Updated SaxonHE to 12.5
- Updated sfm-csv to 9.0.2
- Updated slf4j to 2.0.12
- Updated testcontainers to 1.20.3
- Log name of subclass in log messages of Record.
- Removed direct dependency on poi
- Removed dependency on xlsx-streamer
- Removed direct dependency on tika-parsers-standard-package
- Removed dependency on javax.activation-api

### Changed
- `Record.get(<reference>)` now returns a `RecordValue` object which wraps the actual result.
  It also provides methods to check for an empty (null) value, a 'reference not found' or an error. This is a breaking change to the API.
- A DATAIO_NULL value gets a number appended to avoid multiple null header clashes. E.g., DATAIO_NULL_12.

## [1.3.1] - 2024-08-12

### Fixed
- DATAIO_NULL value when CSV quoted string has multiple new lines (GitHub [issue 238](https://github.com/RMLio/rmlmapper-java/issues/238)).
- Typo in `bump-version.sh`

## [1.3.0] - 2024-05-21

### Changed
- Added small change for mimetypes in new RML.

## [1.2.0] - 2024-05-14

### Fixed
- Exclude `xml-apis` from pom file (See GitHub [issue 2](https://github.com/RMLio/dataio/issues/2)).
- Updated `mysql-connector-j` to 8.2.0
- Updated `ojdbc11` to 23.3.0.23.09

### Changed
- Removed Maven shade plugin See GitHub [issue 2](https://github.com/RMLio/dataio/issues/2)).

## [1.1.0] - 2024-01-17

### Changed
- Use `Charset` instead of `String` for character encoding wherever possible.

### Fixed
- CSVWSourceIterator stopped after a certain number of bytes were parsed (GitLab [issue 21](https://gitlab.ilabt.imec.be/rml/proc/dataio/-/issues/21)). 
  The bug originated from `CSVNullInjector`, it has completely been rewritten into `NewCSVNullInjector`.

### Changed
- JSONRecord: if reference starts with a dot, but not with '$' no longer adding an extra dot

### Added
- Test case for JSONPath starting with two dots and no '$'

## [1.0.4] - 2023-10-31

### Fixed
- Remove (unused) DistributionManagement in pom.xml

## [1.0.3] - 2023-10-31

### Fixed
- Version number + required info for publishing to maven central in pom.xml

## [1.0.2] - 2023-10-31

### Fixed
- Maven central deployment (again)

## [1.0.1] - 2023-10-31

### Fixed
- Maven central deployment

## [1.0.0] - 2023-10-30

### Added
- Prepare for publishing on the Maven central repository.

### Changed
- Require Java 17 (or more recent)
- Use SFM for CSV parsing

### Fixed
- Updated Maven Surefire plugin to 3.1.2
- Removed dependency on Logback
- Updated POI to 5.2.3
- Removed dependency on Commons CSV
- Updated all testcontainers to 1.18.3
- Updated mssql-jdbc to 12.2.1.jre11
- Updated ojdbc11 to 23.2.0.0
- Updated mybatis to 3.5.13
- Updated jOpenDocument to 1.3
- Updated xlsx-streamer to 2.2.0
- Updated rxjava to 3.1.6
- Added source encoding in `pom.xml`
- Removed unused dependency on jackson-annotations.
- Removed dependency on commons-io
- Removed unused code
- Use Jena to query local RDF files instead of Fuseki, eliminating need to start SPARQL endpoint.

### Security
- Updated OpenCSV to 5.8
- Updated JSonPath to 2.8.0
- Updated JSoup to 1.16.1
- Updated PostgreSQL driver to 42.6.0
- Updated mysql-connector to 8.1.0
- Updated jsurfer-jackson to 1.6.4
- Updated apache-any23-encoding to 2.7
- Updated excel-streaming-reader to 4.0.5
- Updated jena-fuseki-* to 4.9.0

[2.5.2]: https://github.com/RMLio/dataio/compare/v2.5.1...v2.5.2
[2.5.1]: https://github.com/RMLio/dataio/compare/v2.5.0...v2.5.1
[2.5.0]: https://github.com/RMLio/dataio/compare/v2.4.2...v2.5.0
[2.4.2]: https://github.com/RMLio/dataio/compare/v2.4.1...v2.4.2
[2.4.1]: https://github.com/RMLio/dataio/compare/v2.4.0...v2.4.1
[2.4.0]: https://github.com/RMLio/dataio/compare/v2.3.0...v2.4.0
[2.3.0]: https://github.com/RMLio/dataio/compare/v2.2.0...v2.3.0
[2.2.0]: https://github.com/RMLio/dataio/compare/v2.1.5...v2.2.0
[2.1.5]: https://github.com/RMLio/dataio/compare/v2.1.4...v2.1.5
[2.1.4]: https://github.com/RMLio/dataio/compare/v2.1.3...v2.1.4
[2.1.3]: https://github.com/RMLio/dataio/compare/v2.1.2...v2.1.3
[2.1.2]: https://github.com/RMLio/dataio/compare/v2.1.1...v2.1.2
[2.1.1]: https://github.com/RMLio/dataio/compare/v2.1.0...v2.1.1
[2.1.0]: https://github.com/RMLio/dataio/compare/v2.0.3...v2.1.0
[2.0.3]: https://github.com/RMLio/dataio/compare/v2.0.2...v2.0.3
[2.0.2]: https://github.com/RMLio/dataio/compare/v2.0.1...v2.0.2
[2.0.1]: https://github.com/RMLio/dataio/compare/v2.0.0...v2.0.1
[2.0.0]: https://github.com/RMLio/dataio/compare/v1.3.1...v2.0.0
[1.3.1]: https://github.com/RMLio/dataio/compare/v1.3.0...v1.3.1
[1.3.0]: https://github.com/RMLio/dataio/compare/v1.2.0...v1.3.0
[1.2.0]: https://github.com/RMLio/dataio/compare/v1.1.0...v1.2.0
[1.1.0]: https://github.com/RMLio/dataio/compare/v1.0.4...v1.1.0
[1.0.4]: https://github.com/RMLio/dataio/compare/v1.0.3...v1.0.4
[1.0.3]: https://github.com/RMLio/dataio/compare/v1.0.2...v1.0.3
[1.0.2]: https://github.com/RMLio/dataio/compare/v1.0.1...v1.0.2
[1.0.1]: https://github.com/RMLio/dataio/compare/v1.0.0...v1.0.1
[1.0.0]: https://github.com/RMLio/dataio/releases/tag/v1.0.0
