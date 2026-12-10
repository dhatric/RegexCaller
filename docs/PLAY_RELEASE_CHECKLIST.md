# Play release checklist (upgrade branch, Dec 2026)

What the code now covers, and what still needs a person.

## Done in code

- Targets API 36 (Play requirement since Aug 31, 2026); compiles against API 37.1.
- AGP 9.5 / Gradle 9.6 / Kotlin 2.4 / latest stable AndroidX.
- No `INTERNET` permission, no analytics or ads SDKs. Only `READ_CONTACTS` plus the
  call-screening role.
- Rules database excluded from cloud backup and device transfer.
- Release build: R8 minify + resource shrinking, debug logs stripped, mapping.txt kept.
- CI on `main` and `upgrade`: unit tests, lint, signed release APK + AAB + mapping.txt.

## Needs a person before the first upload

1. **New upload key.** A release keystore and its password are in public git history
   (commit `0e515de`). Generate a fresh upload key, store it outside the repo, and update
   the `RELEASE_KEYSTORE_BASE64`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS` and
   `RELEASE_KEY_PASSWORD` repository secrets. Enrol in Play App Signing so Google holds the
   app signing key.
2. **Real-device test of the release AAB** (via internal testing track) on Android 14, 15 and 16,
   including a Samsung device:
   - onboarding grants the call-screening role; Phone app stays default
   - Block / Silence / Allow rules behave as described; ALLOW beats BLOCK
   - calls from saved contacts with and without the Contacts permission
   - match counts increase after blocked/silenced calls
   - export then import a backup; privacy policy link opens
   - edge-to-edge: nothing hidden under status/nav bars or the keyboard
3. **Play Console declarations**
   - Data safety: no data collected or shared; data is not transmitted off device.
   - Privacy policy URL: https://dhatric.github.io/RegexCaller/privacy-policy/
   - Content rating questionnaire, target audience (not for children), app category Tools
     or Communication.
   - Store listing: icon 512px, feature graphic 1024x500, at least 2 phone screenshots.
4. **Closed testing requirement.** New personal developer accounts must run a closed test
   with at least 12 testers for 14 days before production access.
5. **Version.** Bump `versionCode` in `app/build.gradle.kts` for every upload after the first.
