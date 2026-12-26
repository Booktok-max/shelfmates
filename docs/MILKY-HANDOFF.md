# Milky Readers → Shelfmates handoff contract

## Producer

Milky Readers lives in `Booktok-max/Milky`. Its canonical sender is
`site/readers-catalog.js::saveHref`, called by the save action in
`site/readers.html`.

For adult books, Milky opens the Shelfmates root URL with these query parameters:

| Parameter | Meaning |
| --- | --- |
| `saveBookTitle` | Required title |
| `saveBookAuthor` | Required author |
| `saveBookIsbn` | Optional ISBN / edition identifier |
| `saveBookCover` | Optional HTTPS cover URL |
| `saveBookDescription` | Optional description |

The producer sends a normal HTTPS URL, not `shelfmates://save`. The website
receiver in `web/src/App.tsx` already captures this exact query contract,
persists it through sign-in, resolves the shared catalogue record, asks the
reader to choose when the match is ambiguous, and writes to the authenticated
user's Firestore shelf only after resolution.

## Android receiver

The native app accepts the same HTTPS URL and parameter names, plus the
legacy `shelfmates://save` URI for compatibility. It stores the validated
request locally until Firebase authentication and role selection are complete.
The receiving account is authoritative; the sender never supplies a user ID.

The Android package/application ID is
`com.aistudio.shelfmates.readery`.

## Android App Links verification

The Android manifest declares the HTTPS host with `android:autoVerify="true"`.
For automatic native opening, publish
`https://shelfmates.atomic-shelf.com/.well-known/assetlinks.json` with the
SHA-256 fingerprint of the certificate that signs the distributed Android app.
Use the Play App Signing certificate if Google Play signs the installed app;
use the release APK signing certificate for direct APK distribution. Do not use
a transient CI debug keystore fingerprint for production.

Until the matching Digital Asset Links statement is deployed and verified,
the website remains the safe fallback and Android may show a chooser rather
than opening the native app automatically.

## Remaining acceptance work

The web receiver currently performs shared-catalogue exact/ambiguous matching.
The first native receiver implementation saves the supplied metadata directly
to the authenticated user's `To Read` shelf; it still needs parity for shared
catalogue resolution, ambiguity selection, and user-selected shelf placement
before the cross-repository flow can be declared fully accepted.
