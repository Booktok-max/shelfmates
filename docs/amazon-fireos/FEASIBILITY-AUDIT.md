# Amazon Fire OS feasibility audit — 2026-12-26

**Scope:** Current remote main only, plus named historical branches for selective reuse.  
**Status:** PARTIAL — source-level audit; local builds and physical Fire hardware not available through this repository inspection.  
**Feature branch:** feat/amazon-fireos-20261226

## Shelfmates — current-main findings

### Reusable foundation
- Native Kotlin / Jetpack Compose application already exists.
- Gradle wrapper and Android GitHub Actions workflow exist.
- Current app module: minSdk 24, targetSdk 36, compileSdk 36.1.
- Firebase Auth, Firestore, Firebase AI, Room, Retrofit/OkHttp, Coil and EPUB reader dependencies already exist.
- Current Firebase backend and Firestore data model should be preserved.

### Fire OS compatibility findings
- Current native sign-in calls Google Credential Manager / Google ID token and Firebase GoogleAuthProvider.
- Current FirebaseService exposes Google sign-in and anonymous sign-in; no Firebase email/password sign-in or account creation methods were found.
- The current login UI displays email and password fields, but the Continue action only requests role selection; it does not authenticate with those fields. This is a concrete existing gap that blocks a reliable non-GMS sign-in route.
- Current dependency catalog includes credentials-play-services-auth and googleid for Google sign-in. Firebase App Check reCAPTCHA is listed by Firebase as Play-services-recommended (not required), while App Check Play Integrity is listed as requiring Play services. Firebase custom App Check providers are supported without Play services but require a secure token-issuance backend. Keep current App Check enforcement intact; test the existing reCAPTCHA path on Fire OS before selecting a custom provider.
- Official Firebase dependency guidance updated 2026-12-18 lists Firebase Authentication, Cloud Firestore and Firebase AI Logic as not requiring Google Play services. The existing Firebase backend can therefore remain; Google Credential Manager/Google ID remains the Google-specific sign-in dependency.
- Main Android manifest currently declares INTERNET, RECORD_AUDIO and MODIFY_AUDIO_SETTINGS and only a launcher activity. It does not currently declare the old branch's incoming HTTPS intent filter.
- Existing app ID is com.aistudio.shelfmates.readery; do not rename without a distribution/upgrade reason.
- Current build signing config expects protected environment variables / keystore. Do not create or commit production signing secrets during this phase.

### Historical work to selectively reuse
Comparison of feat/android-catalogue-shelf-handoff against current main:
- 9 commits ahead, 0 behind.
- Adds CatalogueHandoff.kt, incoming intent capture in MainActivity, Android manifest deep-link intent filter, repository/viewmodel save path, tests and docs/MILKY-HANDOFF.md.
- The handoff model validates HTTPS links against shelfmates.atomic-shelf.com, validates title/author and ISBN, and rejects unsafe cover URLs.
- Its own documentation says Android receiver still lacks web parity for shared-catalogue resolution, ambiguity selection and user-selected shelf placement.
- Selective port is recommended; wholesale merge is not.

### Initial disposition
- Reuse Kotlin/Compose, Room, Firestore data model and most product UI.
- Implement an actual email/password auth path for Fire OS (and make the existing visible fields functional), subject to Firebase configuration and App Check verification.
- Add a Fire OS build variant only after defining how app identity, Firebase app config, App Check and auth providers differ.
- Reintroduce and complete the native handoff from the historical branch with catalogue resolution and end-to-end persistence tests.
- Do not change Firestore rules or production Firebase enforcement without a separately approved security plan.

## StoryPal — current-main findings

### Reusable foundation
- React 19 + TypeScript + Vite frontend is served with an Express backend.
- Existing PostgreSQL-backed account/session, child profile, reading progress, catalogue, AI and media features remain the product source of truth.
- CI uses Node 22 and Bun, TypeScript checking, tests, catalogue database tests, art checks and a production build.
- Existing API client uses relative same-origin URLs and credentials: include.
- Authentication uses an HTTP-only sp_session cookie, secure in production, SameSite=Lax, 14-day TTL.
- StoryPal's current auth uses email/password accounts; no Google Sign-In dependency is required for its core sign-in flow.
- No Android project or Capacitor configuration was found at repository root during the initial source-tree scan.

### Fire OS / wrapper risks
- A bundled Capacitor origin calling a separately hosted API becomes cross-origin. Current SameSite=Lax cookie assumptions and relative API URLs cannot simply be carried over unchanged.
- Need a secure, tested approach for session cookie persistence and CORS. Do not downgrade to localStorage bearer tokens or expose session secrets to JavaScript as a shortcut.
- Audio uses Web Audio API and SpeechSynthesis; both need physical Fire WebView testing, including user-gesture playback, interruptions, voice availability and fallback.
- File import, EPUB/PDF, image generation/display, deep links and external links need WebView/plugin compatibility review.
- Existing child context and privacy protections must be preserved.

### Existing handoff
- Current main contains src/utils/atomicShelfHandoff.ts and test/atomic-shelf-handoff.test.ts.
- It captures Atomic Shelf/Milky-style inbound query parameters, preserves unrelated query parameters, validates UUID or title/author, supports exact ISBN-first matching, and rejects ambiguous title/author matches.
- It builds child-screened catalogue lookup URLs and has dedicated regression tests.
- Do not mislabel this inbound route as StoryPal→Shelfmates. Verify the actual producer/receiver direction before adding any cross-app feature.
- Historical feat/save-to-shelf-handoff is 32 commits behind current main; do not merge it wholesale.

### Initial disposition
- Keep React, Express, database and current business logic.
- Time-box a Capacitor feasibility spike; verify cookies/session, CORS, media/audio, local assets, deep links and offline handling on a Fire tablet.
- If Capacitor cannot preserve the current security/session contract, compare a minimal native WebView shell and a same-origin hosted-shell approach before choosing.
- No backend production configuration changes are authorized in this phase.

## Amazon platform facts verified against current official documentation
- Fire OS is Android-based; Android APK or AAB binaries are accepted for Fire OS release tracks.
- Amazon requires physical-device testing before submission.
- Fire OS and Vega OS have separate release tracks and separate binary formats (Fire OS APK/AAB; Vega VPKG).
- Amazon's current Fire OS device-filtering page (last modified 2026-12-17) lists minimum targetSdk levels: Fire OS 16 = 36, Fire OS 14 = 34, Fire OS 8 = 30, Fire OS 7 = 28, Fire OS 6 = 25.
- Shelfmates current targetSdk 36 satisfies the published minimum for Fire OS 16 and higher listed levels; actual API and library compatibility still needs device testing.
- Amazon notes 64-bit support is needed for devices that no longer support 32-bit apps; preserve 32-bit compatibility where useful rather than removing it blindly.
- Manifest permissions can imply hardware feature requirements and inadvertently exclude Fire tablets; audit each permission/feature pair.

Official references:
- https://developer.amazon.com/docs/app-submission/device-filtering-and-compatibility
- https://developer.amazon.com/docs/app-submission/submitting-apps-to-amazon-appstore
- https://developer.amazon.com/docs/app-submission/presubmission-checklist
- https://developer.amazon.com/docs/fire-tablets/ft-test-app-on-emulator-or-tablet
- https://developer.amazon.com/docs/app-submission/migrate-existing-app

## Outstanding checks
1. Implement email/password authentication for Fire OS; Firebase Authentication itself is documented as not requiring Google Play services. Verify Email/Password is enabled in the Firebase project without changing project settings until authorized. Design account linking so existing Google users can retain their current Firebase UID and shelves.
2. Test current App Check reCAPTCHA on Fire OS; if unsuitable, design a custom provider and secure token-issuance backend rather than disabling enforcement.
3. Inspect exact Shelfmates role/profile creation and guest account upgrade semantics before implementing email/password.
4. Run the existing Shelfmates Gradle workflow and StoryPal CI on the feature branches after any code changes.
5. Inspect StoryPal deployed origin, CORS configuration and cookie domain/SameSite requirements without changing production.
6. Obtain a physical Fire tablet model/Fire OS version and local read-only toolchain inventory.
7. Owner has confirmed Amazon Developer Console access is not yet available; register an account under the intended legal owner before listing/submission.
8. Physical Fire tablet is not available to the owner; use emulator + CI for development, then arrange an independent physical Fire device test before submission. Emulator results must not be represented as physical-device evidence.

## Tests and evidence
- Source files and GitHub trees inspected remotely.
- Branch comparisons performed for the historical handoff branches.
- No local build, unit test, emulator, device install, or physical Fire OS test has been run.
- No application code, backend, database, production credentials, Firebase rules, DNS or store listing changed in this audit.


## Access-constrained execution update — 2026-12-26

The owner confirmed they currently have neither an Amazon Developer Console account nor access to a physical Fire tablet. This does not block code adaptation, builds, automated tests or emulator testing. It does block Appstore listing/submission and final physical-device sign-off. Development validation will be labelled separately as CI VERIFIED, EMULATOR VERIFIED, or PHYSICAL FIRE VERIFIED. No production service, Firebase project setting, account migration, release signing secret or store listing is to be changed as a workaround. The owner intends to register their own developer account; external Fire-device testing will be arranged before submission.
