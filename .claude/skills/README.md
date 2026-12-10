# Claude Code skills for this repo

Project-scoped [Agent Skills](https://agentskills.io) that Claude Code loads automatically
when working in this repository. Each folder holds a `SKILL.md`; Claude reads only the
name/description up front and loads the rest when a task matches.

| Skill | Source | License |
|---|---|---|
| `ringblock-android` | Written for this repo (house rules; read first) | Same as repo |
| `claude-android-ninja` | [Drjacky/claude-android-ninja](https://github.com/Drjacky/claude-android-ninja) @ `5d40f86` | Apache-2.0 |
| `edge-to-edge`, `jetpack-compose-performance`, `adaptive`, `testing-setup`, `android-permissions-security`, `android-intent-security`, `play-policy-insights`, `anr-audit-and-fix`, `r8-analyzer`, `agp-9-upgrade` | [android/skills](https://github.com/android/skills) (Google's official Android skills) @ `3b5552a` | Apache-2.0 |

Third-party content is copied unmodified (minus upstream CI files, README and images).
Before adding or updating one, review its scripts: skills can tell Claude to run them.
Vetting notes from the initial import (Dec 2026):

- `claude-android-ninja/scripts/validate_translations.*`: local file comparison only.
- `play-policy-insights/scripts/`: local manifest/code scanning; `play_store_scraper.py`
  fetches public Play Store listing pages only.
- `r8-analyzer/scripts/`: local analysis; needs `pip install "protobuf>=6.33.4"`.
- No hidden instructions, credential access, or remote-script execution found.

To update: re-copy the folder from upstream at a newer commit, re-vet, and bump the
commit hash above.
