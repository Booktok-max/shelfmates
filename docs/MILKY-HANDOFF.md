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

The producer sends a normal HTTPS URL, not `shelfmates://save`. The web and
native receivers accept this exact URL contract. The web receiver in
`web/src/App.tsx` and the Android receiver in `MainActivity` both retain
the request until the reader has authenticated and completed role selection.

## Shared catalogue resolution and fallback

Both clients use `https://storypal.atomic-shelf.com/api/catalogue` and follow
the same resolution order:

1. If an ISBN is present, search for a matching ISBN-10 or ISBN-13 edition.
2. If no ISBN match exists, search for an exact normalized title + author match.
3. If one shared-catalogue record matches, save that record as a recommendation.
4. If multiple records match, ask the reader to choose the correct record before saving.
5. If no shared-catalogue record matches, save the Milky metadata as a recommendation.
6. Network/server errors do not discard the pending handoff; the reader can retry.

Both clients write under `users/{uid}/bookshelf/{bookId}` in Firestore, with
`googleBooksId` empty for catalogue/Milky recommendations. Shared catalogue
records carry `catalogueBookId`, `catalogueProvider=atomic-shelf`,
`savedAsRecommendation`, `language`, validated `catalogueLinks`, and
`catalogueEditions`. Metadata-only Milky recommendations use a stable
`milky:isbn-...` or `milky:title-...` identity and preserve `sourceIsbn`.
The web flow currently places handoffs on `To Read`; Android uses the same
destination.

## Android App Links verification

The Android manifest declares the live Firebase host
`https://shelfmate-89898.web.app/` with `android:autoVerify="true"`.
The custom alias `shelfmates.atomic-shelf.com` remains accepted by the parser,
but Milky uses the Firebase host until DNS ownership is completed.

The application ID is `com.aistudio.shelfmates.readery`. The Digital Asset
Links statement is now committed at
`web/public/.well-known/assetlinks.json`, using the initial release
certificate SHA-256 fingerprint supplied for this never-before-published app.
The statement is for the Firebase host and is served from
`https://shelfmate-89898.web.app/.well-known/assetlinks.json`. Firebase
Hosting's configuration serves this static file before the SPA rewrite with
`Content-Type: application/json` and `Cache-Control: no-cache`.

The release keystore remains outside Git at
`%USERPROFILE%\AndroidSigning\Shelfmates\shelfmates-release.jks`.
Back it up securely; never commit the keystore or passwords. If Play App
Signing is enabled later, use the Play app-signing certificate fingerprint
for the published Play build if it differs from this initial certificate.

After review and an explicitly approved Firebase Hosting deployment, verify
the URL returns HTTP 200 without redirects and with the correct content type.
On a device with the release-signed app, run
`adb shell pm verify-app-links --re-verify com.aistudio.shelfmates.readery`
followed by
`adb shell pm get-app-links com.aistudio.shelfmates.readery`.
The custom hostname remains a future alias until its Cloudflare DNS CNAME and
ACME TXT records are published and Firebase reports it as hosted.
