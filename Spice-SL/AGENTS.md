# AGENTS.md

Instructions for AI coding agents (Codex, Cursor, Copilot, Gemini and others) working in this repository. Full project guidance is in `CLAUDE.md`. Read it too, because it applies to every agent, not only Claude.

## Secrets: do not read `environment.properties` or `app/keystore/`

`environment.properties` (project root, gitignored) holds keystore passwords, salt keys and DB encryption keys. The `.jks` signing keystores under `app/keystore/` (gitignored) hold the private signing keys.

- Do not open, read, grep, print, quote, encode, copy or summarize either of them, by any tool or shell command. Listing `app/keystore/` to see which files exist is fine.
- When you need to know which keys exist, read the `envProperties["..."]` lookups in `app/build.gradle.kts` instead.
- To check signing, run `./gradlew :app:signingReport`, which prints certificate fingerprints and not passwords.
- If a task seems to need a value from these files, stop and ask the user. Do not read it yourself.
