# Security policy

## Reporting a vulnerability

Please report suspected security vulnerabilities **privately** through GitHub
Security Advisories — do not open a public issue for them:

1. Go to the repository's **Security** tab on GitHub
   ([somilkhan/Eclipse-2](https://github.com/somilkhan/Eclipse-2)).
2. Choose **Report a vulnerability** and describe the issue privately.

This keeps the report private until a fix is ready. There is no separate
security email address for this project; use the advisory form above so the
report stays in GitHub's private channel.

When you report, include what you can:

- Eclipse 2 version (1.0.0), Instagram version and framework + version
  (for example Vector 2.2 / LSPosed 2.1 / LSPatch 1.0 — 1.0.0 needs API 102).
- What an attacker could do, and the steps to reproduce it.
- Relevant logs with anything private removed (companion app → Logs →
  **Save to storage**). Never include passwords, tokens or private messages.

## Supported versions

Only the latest release receives security fixes. At the time of writing that
is **1.0.0** (versionCode 27). Older releases should be updated before
reporting, unless the issue also affects 1.0.0.

## Scope notes

Eclipse 2 is a user-installed Xposed module: the person who installs it opts
in, inside their own Instagram app, with their own account. Reports are most
useful when they show an effect beyond that opt-in — for example data from one
account/app reaching another, a settings/backup file that can be tampered with
to execute or escape, or an installed-module boundary that can be crossed
without the user's own consent. Ordinary feature bugs and hook breakage after
an Instagram update are reliability issues: report those as normal bug reports
(see [CONTRIBUTING.md](CONTRIBUTING.md)), not security advisories.

## What to expect

Reports filed through advisories are reviewed by the maintainer. Please give a
fix a chance to ship before disclosing details publicly. This project has no
paid bug-bounty programme.
