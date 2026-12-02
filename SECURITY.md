# Security policy

## Secrets in this repository

This project is designed to be safe to publish. The following must **never** be
committed:

- `local.properties` (may contain SDK paths and an optional MapTiler key)
- `keystore.properties` (signing passwords)
- `*.jks`, `*.keystore`, `*.p12`, `*.pfx` (private signing keys)
- Any API key, token, or password pasted into source code

All of the above are covered by `.gitignore`. Use the checked-in `*.example`
files as templates and keep real values local.

The MapTiler key is injected into `BuildConfig` from `local.properties` or a
Gradle property. If a key is ever committed by mistake, revoke it in the
MapTiler dashboard and issue a new one; deleting it from the latest commit is
not enough because it remains in git history.

## Reporting a vulnerability

Please do not open a public issue for security problems. Use GitHub's private
security advisory feature on this repository, or contact the maintainer
directly. Include reproduction steps and the affected version.
