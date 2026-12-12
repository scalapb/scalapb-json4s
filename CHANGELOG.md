# Change log

This file tracks all release lines. Master's history below covers changes since
its last common commit with `0.12.x`, `2afe38f` (2023-11-23).

## Unreleased — 1.0.x (master)

- Reject non-ASCII digits in quoted ProtoJSON numbers. Use ASCII digits in numeric
  strings, including exponents.
- Reject invalid ProtoJSON timestamps, including invalid calendar dates and
  offsets, variable-width date and time components, and more than nine
  fractional digits.

## 1.0.0

Use ScalaPB `1.0.0` for generation and runtime. This stable release includes
Protobuf 37 enum JSON names and the error reporting improvements listed in
`1.0.0-RC1` below.

## 1.0.0-RC1

Pair with ScalaPB `1.0.0-RC1` for both generation and runtime. This build uses
protobuf-java `4.37.0` and supports Scala 2.12, 2.13 and 3.

- Honor custom enum JSON names from Protobuf 37. Printing uses the schema's
  JSON name. Parsing accepts the declared enum name, custom JSON name, and
  supported numeric values. Use the matching ScalaPB generator and runtime.

- Include a single nested field path in JSON parsing errors, with repeated-element
  indexes and map keys, and name the expected message type for non-object values.
  Error text changes; accepted inputs are unchanged and original causes are retained.

## 1.0.0-alpha.4

Requires ScalaPB `1.0.0-alpha.8` (generator and runtime), protobuf-java 4.36.2.
Supports Scala 2.12, 2.13 and 3. Upgrade the ScalaPB runtime alongside json4s.
The same resolved-feature handling supports Editions 2023, 2024 and 2026.


- Reject duplicate JSON fields, including alternate proto/JSON spellings of the same field, instead of silently keeping the last value.

- Round-trip empty Any messages as `{}`; reject non-finite Value numbers and Duration nanos outside ±999,999,999 when writing JSON.

- When ignoring unknown JSON fields, omit unknown enum names from repeated fields and maps instead of inserting default values or failing. Unknown numeric proto3 values remain supported.

- Editions 2023/2024/2026: respect resolved scalar presence and enum openness in JSON, and serialize DELIMITED/group messages. Requires the corresponding ScalaPB Editions runtime and generator.

## 1.0.0-alpha.3 — 2026-11-01

Changes since `1.0.0-alpha.2`. ScalaPB remains at `1.0.0-alpha.6`; protobuf and json4s dependency versions are unchanged.

- Update Scala 3 to `3.3.9` and sbt to `1.13.1`.

- Parse and print bracketed ProtoJSON extension names declared in the message descriptor file, its dependencies, or files represented in the TypeRegistry. Preserve extensions inside nested messages, repeated fields and maps; register companions for message-valued extensions.

- Reject unpaired or reversed Unicode surrogates in JSON string values and object keys, including prebuilt json4s trees. Valid supplementary characters remain supported.

- Reject quoted JSON booleans (`"true"` and `"false"`) for boolean values. Use JSON boolean literals; boolean map keys remain strings.

## Unreleased — 0.12.x

No changes yet since `0.12.3`.

## 1.0.0-alpha.2 — 2026-10-12

Changes since `1.0.0-alpha.1` on the master branch.

### Dependencies and platform support

- Update ScalaPB from `1.0.0-alpha.1` to `1.0.0-alpha.6` and protobuf-java
  from `3.25.5` to `4.36.2`.
- Update json4s from `4.0.7` to `4.1.1`. Its Maven group changes from
  `org.json4s` to `io.github.json4s`; update direct dependency declarations
  and overrides accordingly to avoid mixing the two dependency lines.
- Update the Scala cross-build versions to `2.12.21`, `2.13.18`, and `3.3.8`.
- Require Java 11 or newer for Scala 3. Scala 2.12/2.13 retain Java 8 support.
  Building the project requires JDK 11 or newer.
- Check binary compatibility against `1.0.0-alpha.1`. This does not guarantee
  compatibility across the ScalaPB, protobuf, or json4s dependency upgrades;
  validate downstream applications when upgrading.

### Parsing changes

- Bound JSON parsing to 100 nested objects/arrays by default, including the root
  container. `Parser.withNestingLimit` configures this limit. Checks run before
  json4s tree construction for string inputs and before protobuf conversion for
  caller-supplied `JValue` trees. They cover Any-of-Any, Struct/Value, repeated
  fields, maps, and ignored fields. Previously accepted deeper inputs now fail;
  use `new Parser().withNestingLimit(200)` when deeper trusted input is required.
- Reject numeric literals longer than 1024 characters before arbitrary-precision
  conversion. Numeric strings are checked when converted to protobuf numbers.
  This limit is not configurable through `withNestingLimit`; shorten oversized
  numeric representations before parsing.
- Check unsigned ranges before expanding exponents, avoiding expensive integer
  conversion for out-of-range values such as `1e100000000`.
- Treat enum integers outside the signed 32-bit range as invalid instead of
  truncating them into potentially valid values. Proto3 parsing with
  `ignoringUnknownFields` retains its fallback to the zero enum value.
- Accept standard and URL-safe Base64 bytes, with or without padding, and report
  malformed Base64 as `JsonFormatException`. The new decoder rejects whitespace
  in Base64 strings that the previous decoder could accept; remove that whitespace
  before parsing.
- Preserve `google.protobuf.NullValue` oneof presence when reading JSON `null`.
  Supplying another member of the same oneof now triggers overlap validation
  instead of silently ignoring the null-valued member.

### Build and release validation

- Validate all Scala builds on JDK 11 and 21, and Scala 2 artifacts on Java 8.
  Explicit Java release targets constrain bytecode and JDK API usage.
- Run tests, formatting, and binary-compatibility checks on tag revisions before
  publishing. Modernize publishing metadata and release tooling.

## 0.12.3 — 2026-10-12

Changes since `0.12.2` on the `0.12.x` maintenance branch.

### Parsing fixes

- Check unsigned integer ranges before expanding exponents, avoiding expensive
  integer conversion for out-of-range values such as `1e100000000`. Valid unsigned
  boundaries and integral decimal/exponent forms remain supported.
- Treat enum integers outside the signed 32-bit range as invalid instead of
  truncating them into potentially valid values. Proto3 parsing with
  `ignoringUnknownFields` retains its fallback to the zero enum value.
- Preserve `google.protobuf.NullValue` oneof presence when reading JSON `null`.
  Supplying another member of the same oneof now triggers overlap validation
  instead of silently ignoring the null-valued member.
- Accept standard and URL-safe Base64 bytes, with or without padding. Preserve
  all forms accepted by the legacy decoder, including its whitespace handling.
  Malformed Base64 now raises `JsonFormatException` rather than leaking the
  decoder's `IllegalArgumentException`.
- Preserve existing parsing defaults: this branch does not introduce master's
  100-container nesting limit or 1024-character numeric-literal limit.

### Dependencies and platform support

- Update ScalaPB from `0.11.18` to `0.11.21`, protobuf-java from `3.25.8` to
  `3.25.9`, and json4s from `4.0.6` to `4.0.7`.
- Retain the ScalaPB 0.11.x, protobuf 3.x, and json4s 4.0.x dependency lines.
- Update the Scala cross-build versions to `2.12.21`, `2.13.18`, and `3.3.8`.
- Retain Java 8 runtime support for all Scala builds. Building the project now
  requires JDK 11 or newer, with explicit Java 8 bytecode and API targets.

### Build and release validation

- Validate all Scala builds on Java 8, 11, and 21, and check binary compatibility
  against `0.12.2`.
- Run tests, formatting, and binary-compatibility checks on tag revisions before
  publishing. Modernize publishing metadata and release tooling.

## 1.0.0-alpha.1 — 2024-09-30

Changes on master since the divergence from `0.12.x` at `2afe38f`.
The release tag explicitly states: "Do not use. For adjustment with ScalaPB
1.0.0-alpha.1"; this was an experimental integration release.

### Dependencies and platform support

- Move the ScalaPB compiler and runtime from `0.11.14` to `1.0.0-alpha.1`,
  starting the 1.0 prerelease line. Applications remaining on ScalaPB 0.11.x
  should use the `0.12.x` maintenance line.
- Update protobuf-java from `3.25.1` to `3.25.5` and json4s from `4.0.6` to
  `4.0.7`.
- Update Scala 2.12 from `2.12.18` to `2.12.20` and Scala 2.13 from `2.13.12`
  to `2.13.15`. After interim Scala 3.4 updates, settle on Scala `3.3.4` LTS
  for the release, replacing the divergence point's `3.3.1` build.

### Build tooling

- Update sbt from `1.9.7` to `1.10.2`, sbt-protoc to `1.0.7`, and the test,
  formatting, binary-compatibility, and release tooling.
- No library source changes were made between the divergence point and this
  tag; changes in this interval were limited to dependencies and build settings.
