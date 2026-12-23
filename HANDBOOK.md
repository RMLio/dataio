# DataIO Handbook

Written for a CS student who wants to understand DataIO as code.

## Contents

- [DataIO Handbook](#dataio-handbook)
  - [Contents](#contents)
  - [Preface](#preface)
  - [Agent request contract (for AI agents/LLMs)](#agent-request-contract-for-ai-agentsllms)
  - [Architecture and package layout](#architecture-and-package-layout)
  - [Build and test](#build-and-test)
  - [Test organization](#test-organization)
  - [Release process](#release-process)

## Preface

DataIO (`be.ugent.idlab.knows:dataio`) is a Java 17 library that opens data sources and
exposes their contents as `Record`s through three interfaces: an `Iterator` (`SourceIterator`),
a Java `Stream` (`SourceStream`) and an RxJava `Observable` (`SourceObservable`). It reads
CSV, CSVW, Excel, ODS, HTML, JSON, JSON Lines and XML, from local files, remote files,
relational databases, SPARQL endpoints, Web of Things descriptions and WebSockets. It reads
sources incrementally; XML and ODS files are the exception and are loaded in memory. It is
used as a dependency by RML engines (e.g. the RMLMapper).

DataIO is a library only: it has no command-line interface or `main` entry point, and it
performs no mapping or RDF generation itself.

Where things live:

- `README.md`: user-facing overview of the interfaces, iterator reuse via `reset(Access)`,
  JSONPath conventions and the `_PATH` magic property.
- `CHANGELOG.md`: Keep a Changelog format, Semantic Versioning.
- `pom.xml`: the Maven build; the `release` profile publishes to Maven Central.
- `src/main/java/be/ugent/idlab/knows/dataio/`: library source.
- `src/test/java/be/ugent/idlab/knows/dataio/`: JUnit 5 tests.
- `src/test/resources/`: test input files, grouped per format or access type.
- `.gitlab-ci.yml`: GitLab CI (CHANGELOG check, Javadoc check, unit tests, Maven Central deploy).
- `bump-version.sh`: release helper.
- `RELEASE.md`: release steps.
- `TODO.md`: open tasks.

## Agent request contract (for AI agents/LLMs)

<!-- software-handbook contract: 2026-12-21 -->

Every implementation request handled by an AI agent/LLM follows these constraints:

- If the request is a feature or bugfix:
  - fix the specific failing case or issue named in the request;
  - preserve existing passing behavior unless explicitly asked not to;
  - cover the change with a test: extend an existing test where one fits, add one only where none does, and remove the tests of removed or deprecated behavior.
- Leave staging and committing to the maintainer. Edit staged files freely: the maintainer stages what they reviewed, so the unstaged diff shows the new changes.
- Make one coherent patch per request: everything the request needs (code, tests, docs, changelog) and nothing unrelated. A documentation error found along the way is fixed in the same patch.
- Leave the code leaner after every request: remove what the change makes redundant (duplicate tests, parameters and options that no longer do anything, helpers that duplicate each other, comments that only repeat the code), and reuse shared functionality instead of adding a local variant. Use compiler warnings (`mvn compile`), SpotBugs (`mvn compile spotbugs:check`, see Build and test) and IDE inspection to find unused code, and keep Javadoc valid, because CI runs a Javadoc check.
- Fix a transient environment problem (a stale PATH, a shell or editor that needs a restart) in the environment, by restarting or reconfiguring it; add no code that works around it.
- **Push back** when a request would violate an established principle (e.g. breaking test hermeticity). Explain the principle and suggest a documentation-only fix instead of silently implementing the harmful change.
- Keep necessary internal implementation guidance and rationale in the handbook; put end-user and developer-facing setup, usage and workflows in the README. Give each fact one home in the repo and cross-reference rather than duplicate it. Code and docs stand on their own: they reference published sources (such as specifications) and no planning notes or files outside the repo.
  - Update only the documentation affected by the change, integrated into the relevant existing section.
  - This contract holds only general rules for handling a request; project-specific guidance goes in the chapter on that topic.
- Do not stop at making tests green; align the implementation with the specification or intended design, and document necessary semantic rationale in the handbook.
- Update existing tests (code or fixtures) in the same patch when the change requires it, and list each update with its reason in the hand-over. Never weaken a test only to make it pass.
- Update `CHANGELOG.md` for every change when the project keeps one, internal ones included (tests, CI, refactoring, removed code): keep `## Unreleased` a short summary of what changed since the last release: a line names the change and points to the documentation that describes it, repeating none of its detail. A feature that is new since the last release is one Added line, which later fixes update instead of getting lines of their own. Each line covers one concern; changes of the same concern share a line (such as editorial changes, or updated dependency versions). A line states what is true now, without the old behavior; a fix that only removes a divergence that should not have existed (one part behaving unlike the rest) gets a few words in the line of its concern at most.
- Before handing over, review the patch as the maintainer would (correctness, leaner code and docs, changelog) and fix what you find, so the maintainer's review is the last round.
- Before a release, review everything changed since the previous release (the code for correctness, the documentation and changelog for accuracy and brevity), check the dependencies (undeclared, outdated, vulnerable, unreleased), and list the open items that change the released artifact, so they ship in this release.
- Hand over in one short message: what is ready (with a commit message), what needs the maintainer's judgement (each non-obvious removal or changed test, with its evidence), what was verified (commands and results), and the maintainer's next actions in order. Details belong in the changelog and docs.
- Check whether `README.md` needs updates for user-visible behavior or workflow changes, and update it when needed.
- Write documentation (this handbook, READMEs, `TODO.md`, `CHANGELOG.md`, code comments) about the current state only, as plain positive statements: say what is true now. Leave out the contrast ("X, not Y"), earlier behavior and alternatives that were considered; those belong in the commit message. Keep a negative only when it is the point itself, such as a prohibition, a warning, or a known limitation. Break the lines of code comments and Markdown at sentence and clause boundaries; a line is as long as its clause.
- If there are difficulties during fulfillment, document them in the most appropriate existing handbook location (create a new chapter only when truly necessary) so future requests start with better context.
- A preference or principle that the maintainer states while handling a request is documented so that every later request follows it: a general one in this contract (and in the software-handbook skill it comes from), a project-specific one in the handbook chapter it belongs to. When it is unclear which, ask.
- When a request is a list of feedback (such as a `TODO.md`), clean up after handling it: remove the items that are done, keep every open item as a clear task (an open question or an offered follow-up is an open item), and remove temporary files created along the way.

## Architecture and package layout

All source is under `be.ugent.idlab.knows.dataio`. The data path is
`Access` -> `SourceIterator` / `SourceStream` / `SourceObservable` -> `Record`.

| Package | Role |
| --- | --- |
| `access` | `Access` (serializable): opens a source and returns an `InputStream`, plus datatypes and content type. Implementations: `LocalFileAccess`, `RemoteFileAccess`, `HTTPRequestAccess`, `RDBAccess` (with `DatabaseType`), `SPARQLEndpointAccess`, `SPARQLLocalFileAccess`, `WoTAccess`, `WebSocketAccess`, `VirtualAccess`. `COMPRESSION` lists supported compressions. `MessageAccess` opens an unbounded source as a `MessageStream` of messages: `KafkaMessageAccess`, `WebSocketMessageAccess`. |
| `compression` | Compression helpers (`Compression`, `Compressor`). |
| `iterators` | `SourceIterator` (abstract; `Iterator<Record>`, `Serializable`, `AutoCloseable`) and one implementation per format: CSV, CSVW, Excel, HTML, JSON, JSON Lines, ODS, XML. `csvw/` holds the CSVW configuration and its builder; `xpath/` holds the namespace resolver for the XML iterator. |
| `streams` | `SourceStream` and per-format implementations (CSV, CSVW, Excel, JSON, ODS, XML). |
| `flow` | `base/SourceObservable` and per-format RxJava observables in `observables/` (CSV, CSVW, Excel, JSON, ODS, XML). |
| `record` | `Record` (value lookup via `get`, datatype via `getDataType`, elements with their natural datatype via `getValues`), `RecordValue`, `NaturalValue`, and one record class per format. |
| `export` | Output: `Export`, `FileExport`, and `RDFExport`, which writes RDF quads (see README). A tar entry states its size first, so `Compressor` keeps a tar's content in memory until close; Jena writes every serialization but N-Triples and N-Quads from a whole dataset, so `RDFExport` collects those quads until close. |
| `exceptions` | CSV header/row validation exceptions and `InvalidReferenceException`. |
| `utils` | `Utils`, `NAMESPACES`, `NewCSVNullInjector`. |

Iterators, streams and observables are serializable; the `serializability` tests guard this.

Format iterators read UTF-8, so `LocalFileAccess` and `RemoteFileAccess` give their content in UTF-8:
the package-private `FileStreams` decompresses, strips the byte order mark
and, for another encoding, decodes and re-encodes the stream as it is read.
It closes the opened stream when that setup fails.
This encoding is for text formats:
an XML document declares its own encoding, and Excel and ODS files are binary,
so their callers give UTF-8, the default.
An access gives its stream as it decodes it,
and `CSVWSourceIterator` decodes that stream with its configuration's encoding.
A caller gives a CSV file's encoding to one of them:
to the CSVW configuration with a UTF-8 access, or to the access with a UTF-8 configuration.

Unbounded sources have an interface of their own, `MessageAccess`.
An `Access` gives one `InputStream`, which a format iterator reads to its end,
so it fits bounded sources only.
A Kafka topic or WebSocket never ends, and each of its messages is a complete document:
a `MessageStream` gives the messages one by one,
and the consumer parses each with a format iterator over a `VirtualAccess`.
A `KafkaConsumer` belongs to one thread,
so closing a `KafkaMessageAccess` stream from another thread only wakes the waiting poll,
and the thread in `next()` closes the consumer.

`Record.getValues` gives a reference's result elements with their natural datatypes,
so consumers need no format-specific evaluation.
Its default implementation is based on `get` and `getDataType`;
the CSV, Excel and ODS records use it.
Datatypes from `RDBAccess`, Excel and ODS are full XSD IRIs,
and `RDBAccess` gives doubles, dateTimes and booleans in one lexical form per value, whatever form the driver gives (a double as Java writes it, `20.0`); a canonical form is left to the engine.
A JSON number is typed by its token, as RML-IO-Registry types it by its fraction:
`JSONSourceIterator`'s parser reads a number with an exponent and without fraction, such as `1e3`, as an integer.
`XMLRecord` overrides it with `iterate`'s values:
a node is an `xsd:string`, its XPath string value (an element with children gives the text of its descendants),
also when empty, and an atomic value, such as `count(*)`, has the XSD datatype of its XPath type.
`CSVRecord` names columns exactly;
in an SQL result (`RDBAccess`) it also finds a column in upper or lower case, as databases fold unquoted names.
`JSONRecord` overrides it, because `get` gives no list for an indefinite path
and follows JsonPath's global `Configuration.defaults`:
it evaluates the reference with a JsonSmart configuration of its own, without options,
and caches the compiled paths.
`Record.iterate` evaluates a query as `getValues` does,
and gives a `JSONRecord` per element or an `XMLRecord` per item as its node.

`SourceIterator.reset(Access)` points an existing iterator at another source so that
expensive setup (parser, compiled expression) is reused. The XML, JSON and CSVW iterators
implement it; the others throw `UnsupportedOperationException`. A reset iterator is stateful
and belongs to a single thread. The README documents the measured gains.

## Build and test

- Java 17 (`java.version` in `pom.xml`); Maven.
- A library that dataio does not use is declared only to raise the version a dependency brings, also for dataio's consumers (Maven takes the nearest declaration): `commons-validator` 1.11.0 over odfdom's 1.7, whose commons-beanutils 1.9.4 has CVE-2025-48734. Check `mvn dependency:tree` after a dependency update.
- Build and install locally: `mvn install`.
- All tests: `mvn test`.
- One test class: `mvn test -Dtest=CSVIteratorTest`; a nested class: `-Dtest='DatabaseTest$PostgreSQLTest'`.
- Surefire's default excludes are replaced by an empty exclude so that JUnit 5 `@Nested`
  classes run.
- Tests that need Docker (Testcontainers): `DatabaseTest` (PostgreSQL, MSSQL, MySQL, Oracle
  containers), `HTTPRequestTest$SolidTests` (Community Solid Server image)
  and `KafkaMessageAccessTest` (Apache Kafka image; skipped without Docker).
  Other servers run in-process: Fuseki for `SPARQLTest`, the JDK `HttpServer` for `WoTTest` and
  `HTTPRequestTest`, and a Java-WebSocket server for `WebSocketAccessTest`.
- SpotBugs is the linter: `spotbugs-maven-plugin` 4.10.3.0
  with SpotBugs 4.10.3 is declared under `<pluginManagement>` in `pom.xml`. It is bound to no
  lifecycle phase, so builds and CI never fail on findings; run it on demand with
  `mvn compile spotbugs:check`. Its findings are mostly `EI_EXPOSE_REP`/`EI_EXPOSE_REP2`
  (records and CSVW configuration hold caller-owned collections) and `CT_CONSTRUCTOR_THROW`.
  No formatter is configured.
- The tests run on Linux or in a container. Docker must be running for the Testcontainers
  tests (with Docker Engine 29 or later, add `-Dapi.version=1.44`). On Windows, the
  file-access tests fail because of `file:` paths (`/C:/…`). Full suite in a container:
  `docker run --rm -v "$PWD":/src -w /src -v /var/run/docker.sock:/var/run/docker.sock maven:3.9-eclipse-temurin-21 sh -c 'TESTCONTAINERS_HOST_OVERRIDE=$(getent ahostsv4 host.docker.internal | head -1 | cut -d" " -f1) mvn -B verify -Dapi.version=1.44'`.
  Testcontainers gets the IPv4 address of `host.docker.internal`,
  because the MSSQL test cannot reach the container through the host name.

CI (`.gitlab-ci.yml`) has stages `lint`, `build`, `unittests` and `deploy`.
The lint stage holds the included `CHANGELOG` check (shared `rml/util/ci-templates` project),
which fails when `CHANGELOG.md` is not updated.
On every branch except `main`:
- `Build` compiles and resolves every dependency and plugin of the tests,
  and passes its local Maven repository to the later jobs as an artifact.
  It keeps that repository in a cache keyed on `pom.xml`,
  so that Maven Central serves the dependencies about once per `pom.xml` and does not rate-limit them (HTTP 429).
- `Tests` runs every test that is not tagged `docker`, so a new test class runs without CI changes.
- `.Docker tests` runs the tests tagged `docker` (Testcontainers), a job per container, with Docker-in-Docker:
  a new Docker test class needs the `docker` tag and an entry in its matrix.
  The job is hidden, so CI does not run it, because the project's runners have no Docker;
  run these tests locally (see the container command above).
- The included Javadoc check runs in the `unittests` stage, with the `Build` artifact, so Javadoc must build cleanly.

The release jobs (see Release process) download no artifacts.

## Test organization

- Test classes mirror the main packages: `access`, `iterator`, `stream`, `flow`, `records`,
  `export`, `serializability`, `utils`.
- `cores/` holds shared base classes: `TestCore` (shared evaluators such as `evaluate_0000`,
  record comparison, local access creation, serialization simulation),
  `StreamTestCore` and `ObservableTestCore`. Per-format tests reuse these evaluators so that
  iterator, stream and observable tests check the same expectations against the same inputs.
- `src/test/resources/` groups inputs per format (`csv`, `csvw`, `excel`, `ods`, `html`,
  `json`, `xml`, `stax`) and per access type (`access` with `compression`, `local_access`,
  `sparql`, `wot`, `db_setup` with SQL setup scripts per database, `community_solid_server`
  with server config and pod contents). File names carry the case they cover, e.g.
  `1001_header_short.csv`, `0002_BOM.csv`.
- Logging during tests is configured by `simplelogger.properties` and `logback-test.xml`.

## Release process

Step-by-step instructions are in [RELEASE.md](RELEASE.md); this section explains the tooling.

Before it commits, `bump-version.sh` checks that no dependency is a `-SNAPSHOT`.

`bump-version.sh` accepts a version `X.Y.Z` or `testrelease-*` and stops on any other
format. A `testrelease-*` version gets a tag with that bare name and leaves `main` alone;
a release moves `main` to its tag as a fast-forward, last, after the next `-SNAPSHOT` is pushed. A pushed tag runs the
`Maven Central Deployment` job of the shared CI template (`Maven-Central.gitlab-ci.yml` in
`rml/util/ci-templates`), which runs `mvn clean deploy -P release`.
A `v*` tag also runs the `Github Release` job (`Github-Release.gitlab-ci.yml`),
which creates the GitHub release of the tag with its `CHANGELOG.md` section as notes.
