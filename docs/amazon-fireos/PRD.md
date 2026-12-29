# Amazon Fire OS Editions — Joint Product & Engineering PRD

**Status:** Approved to investigate and implement on isolated feature branches  
**Created:** 2026-12-26  
**Products:** Shelfmates and StoryPal  
**Canonical owner:** Booktok-max/shelfmates  
**Companion implementation:** Booktok-max/StoryPal  
**Initial target:** Amazon Fire tablets (Fire OS / Android-compatible devices)  
**Excluded from initial release:** Fire TV, Amazon Vega OS, iOS, and unrelated product redesigns

## 1. Executive decision

Produce two independently installable Amazon Appstore editions by reusing the existing products.

- **Shelfmates:** retain the existing native Kotlin / Jetpack Compose Android application. Add a Fire OS-compatible distribution/build path and adapt integrations that depend on Google Mobile Services (GMS).
- **StoryPal:** retain the existing React + TypeScript frontend, Express backend, database, and product behaviour. Add a native Android application shell (Capacitor is the leading candidate, subject to a short technical spike) rather than rewriting the product in Kotlin.
- **Shared journey:** preserve and verify the existing book identity, save-to-shelf and account/session handoff between StoryPal and Shelfmates. Do not invent a new integration contract until the current one has been inspected end-to-end.

This is a port and packaging programme, not a greenfield rebuild.

## 2. Repository baselines and work branches

| Product | Repository | Baseline main SHA (2026-12-26) | Work branch |
|---|---|---|---|
| Shelfmates | https://github.com/Booktok-max/shelfmates | `c254ed9584c691f3e0cb41f18a3da423d91dca54` | `feat/amazon-fireos-20261226` |
| StoryPal | https://github.com/Booktok-max/StoryPal | `dc8d5d8f6a3c61dc04d22ebf7f32ff51dae75a78` | `feat/amazon-fireos-20261226` |

Both branches are created from their respective current `main` refs. Local checkout state has not been inspected and must not be inferred from GitHub.

## 3. Product goals

1. Install and run both products on supported Amazon Fire tablets without requiring Google Play Store or Google Play Services.
2. Preserve each product's current user-facing capabilities and data.
3. Preserve authentication, privacy, child safety, book identity and reading progress.
4. Preserve and verify StoryPal-to-Shelfmates save/handoff behaviour.
5. Produce reproducible debug and release builds, signed distribution artifacts, device-test evidence and Amazon Appstore submission materials.
6. Keep existing web and conventional Android distribution paths working.

## 4. Non-goals

- Rewriting Shelfmates in another framework.
- Rewriting StoryPal's React UI or Express backend.
- Replacing the existing database, authentication authority or shared catalogue.
- Adding Fire TV or Vega OS support in this release.
- Publishing, deploying backend changes, changing production credentials, migrating data, or altering DNS without separate explicit approval.
- Removing or merging historical branches without review.

## 5. Existing implementation to reuse

### Shelfmates

Current main contains a native Kotlin / Jetpack Compose Android app, Gradle build, Room, Firebase Authentication, Firestore, Firebase AI, Retrofit/OkHttp, Coil, EPUB support, unit/instrumentation tests and GitHub Actions CI. Current Gradle configuration sets minSdk 24, targetSdk 36 and applicationId `com.aistudio.shelfmates.readery`.

The build currently references Google Credential Manager / Google Sign-In, Google web OAuth client ID, Firebase App Check reCAPTCHA and Google Books/Gemini keys. Each must be classified as: works without GMS, replaceable, optional, or blocker on Fire OS. Do not assume all Firebase services require Play Services, and do not assume Google identity/reCAPTCHA flows work on Fire tablets.

### StoryPal

Current main contains a React 19 + TypeScript + Vite frontend, Express backend, PostgreSQL-backed identity/session and reading data, catalogue and import services, AI illustration/narration/chat features, and automated CI/tests. Node.js 22 and Bun are used in CI. No Android project or Capacitor configuration was found at repository root during initial inspection.

The current server supports same-origin web operation and cookie-based sessions. The mobile architecture must preserve secure session handling, API origin configuration, file/audio access, deep links and child-safety controls. The production API host and deployment contract must be verified before app configuration is committed.

## 6. Existing work and reuse investigation

Historical work must be reviewed before replacement:

- Shelfmates `feat/android-catalogue-shelf-handoff` is 9 commits ahead of current main and contains Android manifest/activity, a `CatalogueHandoff` model, repository/viewmodel integration, tests and `docs/MILKY-HANDOFF.md`.
- Shelfmates `feat/web-pwa` is 16 commits behind current main and must not be used as a current baseline without selective comparison.
- StoryPal `feat/save-to-shelf-handoff` is 32 commits behind current main and must not be merged wholesale. Extract only still-valid contract/tests after comparing with current main.
- Existing StoryPal PRDs explicitly described native Android packaging as outside the prior scope. This document amends that scope for the Amazon edition only; it does not replace the general product PRD.

The Android handoff branch is a strong candidate for selective reuse, but its contract, auth continuation and current-main compatibility must be verified before cherry-picking or reimplementing.

## 7. Functional requirements

### 7.1 Shelfmates Fire OS edition

- [ ] A Fire OS-specific application identity/distribution configuration is defined without accidentally changing the existing Play/Android application identity.
- [ ] App launches and navigates on target Fire tablets.
- [ ] Discovery, search, book details, shelves, reading and progress work.
- [ ] Existing local Room data and remote user data remain intact.
- [ ] Authentication has a supported Fire OS path (email/password or a validated Amazon-compatible identity option); Google sign-in is not assumed.
- [ ] Firebase Auth/Firestore/AI and App Check dependencies are tested independently for GMS dependence.
- [ ] Any unavailable service fails clearly and safely; no silent authentication downgrade.
- [ ] Save/handoff resolves the correct book identity and persists to the intended user's shelf.
- [ ] No secrets or signing material are committed.

### 7.2 StoryPal Fire OS edition

- [ ] A maintainable native Android shell is added without duplicating the web product.
- [ ] Existing React app remains the UI source of truth.
- [ ] Existing Express/API and database remain the data authority.
- [ ] Secure login, registration, password reset and session persistence work on device.
- [ ] Reading, page navigation, progress, child profiles and parental controls work.
- [ ] Audio narration and microphone/audio permissions work on Fire OS.
- [ ] Illustration and other media loading work with the app's network/security policy.
- [ ] Offline and interrupted-network states are understandable and do not corrupt progress.
- [ ] Deep links and external reading links behave correctly.
- [ ] API host and production configuration are explicit; no local/dev URL ships in release.

### 7.3 Cross-app handoff

- [ ] Document current producer and receiver contract, including URL/intent, fields, version, auth/session continuation and error states.
- [ ] Test each existing producer-to-receiver handoff path on Fire tablets. Current code evidence shows StoryPal captures Atomic Shelf/Milky-style inbound handoff parameters; do not label this as StoryPal→Shelfmates unless a producer path is found.
- [ ] Correct title/author/ISBN/edition identity is retained; ambiguous matches require user confirmation.
- [ ] User can select/create a shelf and complete save.
- [ ] Save is visible after refresh/relaunch and later sign-in.
- [ ] Duplicate saves are handled according to current product rules.
- [ ] Failure is never represented as success.
- [ ] Test both apps installed, receiver missing, signed-out, network interrupted and unsupported link cases.

## 8. Non-functional and compliance requirements

- Fire tablet layouts support portrait and landscape, large text and accessibility scaling.
- App startup, reading, search, shelf and audio performance are measured on physical hardware.
- Least-privilege permissions; microphone only when a feature requires it.
- Child privacy, age rating, parental controls, data collection disclosures, AI safety and third-party content rights are reviewed before submission.
- No Play Store/GMS dependency is silently assumed.
- Network traffic uses TLS; sessions and tokens are stored using platform-appropriate secure storage.
- Release artifacts are reproducible and signed with protected, untracked signing material.

## 9. Proposed technical approach

### Shelfmates

Keep Kotlin/Compose. Add a dedicated Fire OS build flavour or distribution configuration only after confirming the cleanest Gradle approach. Separate app IDs, signing, auth providers and service configuration where needed. Prefer small provider abstractions over forking product logic.

### StoryPal

Run a time-boxed Capacitor feasibility spike. Verify support for the required Fire OS API level, WebView, cookies/session model, audio, file access, deep links and permissions. If Capacitor cannot meet a critical requirement, compare a minimal native WebView shell before considering a rewrite. Keep the Express backend remote and unchanged unless a separately approved API adjustment is necessary.

## 10. Access-constrained validation and release strategy

The project owner currently has neither a physical Amazon Fire tablet nor Amazon Developer Console access. This is **not a development blocker**; it is a release-validation and submission dependency.

### Development can proceed without either prerequisite
- Use the Android emulator for API-level, install, launch, layout, navigation and automated UI testing. Configure a Fire-compatible virtual device profile where available; label it as an emulator, not a physical Fire OS result.
- Use GitHub Actions for reproducible Gradle builds, unit tests, lint/type checks and StoryPal tests.
- Use static dependency/manifest/API audits and targeted regression tests for GMS assumptions, permissions, deep links, session handling and handoff.
- Produce unsigned/debug APKs and non-production release-candidate artifacts as appropriate. Do not create or commit release signing credentials.
- Keep all production Firebase, Firestore, StoryPal API, database, CORS and cookie settings unchanged.

### Final release dependencies
- Owner creates and retains the Amazon Developer account and Console access. The account must be under the legal person/entity that should own both listings.
- Before Appstore submission, arrange a real Fire tablet test through an independent tester, partner or available Amazon testing programme. Capture model, Fire OS version, install evidence, screenshots/video, logs and completed test checklist.
- Confirm account access, app ownership, privacy disclosures, child-safety/store metadata and signing ownership before creating final listings.
- No Appstore submission or publication occurs without separate explicit approval.

### Evidence labels
- **EMULATOR VERIFIED** — passed on named emulator image/API; not proof of physical Fire OS.
- **CI VERIFIED** — passed in a named remote CI run.
- **PHYSICAL FIRE VERIFIED** — passed on a named Fire tablet and Fire OS version.
- **NOT TESTED** — no evidence yet.
A release-critical requirement cannot be marked fully accepted using emulator or CI evidence alone.

## 11. Estimates

Initial engineering estimates (one developer; existing services available; excludes Amazon review queue and procurement lead time):

| Workstream | Estimate |
|---|---:|
| Shelfmates compatibility, adaptation, packaging and QA | 7–12 working days |
| StoryPal architecture spike, shell, integration, QA and packaging | 10–16 working days |
| Shared handoff regression and coordinated release preparation | 2–4 working days, partly overlapping |
| Combined elapsed programme | Approximately 3–5 weeks with parallel work |

These estimates are provisional until the full dependency, API, local environment and physical-device audits are complete. Blockers, external account approval and unavailable hardware may extend them.

## 11. Prerequisites and owners

| Requirement | Status |
|---|---|
| Amazon Developer account and Console access | Owner to register; not yet available |
| Physical Fire tablet (preferably Fire HD 10 or newer) | Not owned/available; arrange external tester before submission |
| Android Studio, compatible JDK, Android SDK/build tools | Local environment audit required |
| Node.js 22, Bun and StoryPal dependencies | Local environment audit required |
| Existing Firebase/Amazon auth configuration and provider feasibility | Audit required |
| StoryPal production API URL, CORS and cookie/session configuration | Audit required; no production changes authorised |
| Separate release signing keystore and protected passwords | To create/store securely; never commit |
| App icons, screenshots, store descriptions and support contact | To prepare |
| Public privacy policy and child-safety disclosures | Review required |
| Physical-device test plan and test accounts | To prepare |

## 12. Delivery milestones and gates

1. **M0 — Baseline and architecture audit:** inventory current source, tests, dependencies, workflows, local environment and existing handoff work. Deliver a reuse matrix and blockers.
2. **M1 — Fire OS feasibility:** verify device/API compatibility, auth, audio, networking, packaging toolchain and signing plan. Confirm architecture before broad implementation.
3. **M2 — Shelfmates implementation:** Fire OS variant, GMS-independent paths, focused tests and debug APK.
4. **M3 — StoryPal implementation:** Android shell, secure sessions, media/audio, tablet adaptation and debug APK.
5. **M4 — Cross-app acceptance:** device-level handoff and data persistence tests.
6. **M5 — Release candidate:** signed build, regression, security/privacy/compliance review and store assets.
7. **M6 — Amazon submission:** submit only after explicit user approval.
8. **M7 — Publication:** confirm approval and install from Amazon Appstore.

## 13. Acceptance evidence

Each requirement is tracked with exactly one status:
- DONE — VERIFIED
- IMPLEMENTED — UNVERIFIED
- PARTIAL
- MISSING
- BLOCKED
- PARKED

Evidence must include exact branch/commit, changed files, commands, CI run, test results, device/OS model and reproducible user journey. A successful compile or unit test alone does not establish app acceptance.

## 14. Safety and change control

- Work only on the named feature branches.
- Preserve all unrelated and user-owned changes.
- No reset, clean, stash, rebase, force-push, deletion or branch replacement.
- No production writes, database migrations, credential rotation, DNS changes, deployment, merge or Appstore submission without separate explicit approval.
- No secrets in source, logs, CI artifacts or PRDs.
- At each milestone report percentage complete/remaining, ETA or reason unavailable, scope coverage/drift, repo/path/branch/base/current SHA, local state availability, exact files, tests, acceptance status, blockers and next three actions.
- Local checkout status cannot be inferred from remote GitHub state. If local builds/device tests are needed, request a read-only local inventory and preserve the user's existing work.

## 15. Immediate next actions

1. Implement and test the smallest safe Shelfmates Fire OS authentication/handoff slice on the isolated branch; do not change Firebase project settings or migrate accounts without approval.
2. Run the StoryPal shell/session feasibility spike without changing production API, cookie or CORS settings; preserve the current HTTP-only session security model.
3. Establish emulator/CI evidence now, while the owner registers the Amazon Developer account and an external physical-device test is arranged for the release gate.

**Current state at PRD creation:** branches created; no application source code, backend, production service, credentials, database or store listing changed. Documentation commit is the first remote change on each feature branch. **Access update (2026-12-26):** owner has confirmed no physical Fire tablet and no Amazon Developer Console account. Development proceeds using emulator and CI evidence; physical Fire testing and Appstore submission remain explicit release gates.

**Audit amendment (2026-12-26):** Shelfmates current native sign-in only exposes Google Credential Manager and anonymous sign-in; the visible email/password fields do not currently call Firebase email/password methods. Fire OS therefore requires a real supported sign-in path, not merely hiding Google sign-in. The existing native Shelfmates handoff branch is 9 commits ahead of current main, but current main does not yet include its Android intent receiver. StoryPal currently captures Atomic Shelf/Milky-style inbound query parameters and resolves child-screened catalogue matches; it uses same-origin relative API calls and secure HTTP-only sp_session cookies. A bundled Capacitor app calling a remote API changes the origin and needs a deliberate cookie/CORS/session design. These findings are recorded in FEASIBILITY-AUDIT.md.
