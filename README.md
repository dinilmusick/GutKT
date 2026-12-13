# GutKT

Global Utilities (`Gut`) for Kotlin / Android in the **ULTRST Armada** ecosystem.

## Responsibilities
- Deterministic `GutResult` error handling
- Strict HTTPS URL validation & normalization (`UrlValidator`)
- Semantic version parsing & comparison (`Semver`)
- Exponential backoff with jitter (`BackoffPolicy`)
- String & collection utilities (`GutStrings`)

## Layering
`GutKT` sits at the foundation of the `*KT` suite (`GutKT` -> `KrnlKT` -> `FrnlKT` -> `KloksKT` -> `FloksKT` -> `SkipoKT`) and contains zero domain or UI logic.

## Build & Test
```bash
gradle test --no-daemon
```
