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
`web/src/App.tsx` and the Android receiver in `MainActivity` both retain the
request until the reader has authenticated and completed role selection.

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
but Milky uses the Firebase host until DNS ownership is completed. Automatic
opening requires a public Digital Asset Links statement at
`https://shelfmate-89898.web.app/.well-known/assetlinks.json`, served over
HTTPS without redirects and with the correct release signing certificate.

The application ID is `com.aistudio.shelfmates.readery`. The Android release
signing configuration expects `KEYSTORE_PATH`, `STORE_PASSWORD`, and
`KEY_PASSWORD`; CI currently builds a debug APK and does not have the release
keystore. Do not publish a debug or guessed fingerprint as the production
association. Obtain the SHA-256 certificate fingerprint from the Play Console
App Signing page if Play App Signing is used, or from the actual release
keystore if the APK is distributed directly.

After the release fingerprint is supplied, add the matching statement to
`web/public/.well-known/assetlinks.json`, deploy the Shelfmates web root, and
verify the domain on a device with `adb shell pm verify-app-links --re-verify
com.aistudio.shelfmates.readery` followed by
`adb shell pm get-app-links com.aistudio.shelfmates.readery`.

Firebase Hosting previously ignored dotfiles through `**/.*`; this branch
removes that exclusion and sets the correct JSON content type so a future
`web/public/.well-known/assetlinks.json` is deployable. The file itself remains
blocked on the actual release signing fingerprint. The custom domain also
remains blocked on DNS ownership records. No production assetlinks file or
deployment is created by this feature branch.
