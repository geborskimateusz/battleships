# Step 1 — setup

## Done

- Latest stable versions (checked 2026-12-02 against the official release listings and Maven Central metadata):
  - JDK Temurin 27.0.1.1+4 (latest GA; LTS would be 25)
  - Gradle 9.9.3 (wrapper generated and committed)
  - Kotlin Gradle plugin 2.5.0
  - JUnit BOM 6.1.3 + `kotlin("test")`
- `settings.gradle.kts`, `build.gradle.kts` (plugins `kotlin("jvm")`, `application`; `jvmToolchain(27)`; main class `jd.mg.ships.MainKt`; JUnit Platform).
- `Bot.kt` copied unchanged to `src/main/kotlin/jd/mg/ships/tournament/api/Bot.kt` (verified with `diff`).
- Stub `Main.kt`, `SmokeTest.kt`.
- Root `CLAUDE.md` (`@claude/CLAUDE.md`), `claude/CLAUDE.md`, `RUNBOOK.md` (now in the session folder, D27; incl. unresolved questions for recruiters).

## Verified

`./gradlew build run` → BUILD SUCCESSFUL; 1 test, 0 failures; run prints `battleships: setup OK`.

## Notes / open issues

- JDK 27 is non-LTS. Kotlin 2.5.0 compiles for it without issues. If the recruiters' machine lacks JDK 27, Gradle toolchain will fail; fallback: change `jvmToolchain(27)` → `25`. Bot source itself is version-agnostic.
- `claude/commands/` empty until step 6 (later renamed `claude/prompts/`, and the `.claude/` symlink removed: D28).

## Update (end of session)

JDK switched to **25 LTS** (D24). Build and all 48 tests pass on 25. Docker image added later (D25), so reviewers need no local JDK.
