# Security Summary

**Reviewed Files**: 22
**Issues Resolved**: 6

### Issues Resolved
| Area | File | Line | What Was Happening | Impact | Status | How It Was Fixed |
|---|---|---|---|---|---|---|
| Direct Geocoder API Calls in Client APK | `app/src/main/java/com/example/location/MapProvider.kt` | 181 | Client APK called Yandex HTTP Geocoder directly with an embedded `?apikey=` query parameter, exposing server-grade geocoding credentials if extracted from the APK. | High | Fixed | Removed all `geocode-maps.yandex.ru` HTTP calls from the APK (`0` matches verified in compiled DEX). Routed geocoding through an HTTPS backend proxy (`backend/server.js`) with Android `Geocoder` and Uzbekistan offline anchor fallbacks. |
| Unencrypted Customer PII in Local DataStore | `app/src/main/java/com/example/data/UserPreferencesStore.kt` | 64 | Phone numbers, saved delivery addresses, GPS coordinates, and cart backups were persisted in plaintext inside Jetpack Preferences DataStore. | High | Fixed | Added `SecurePiiCipher` (`app/src/main/java/com/example/security/SecurePiiCipher.kt`) backed by `AndroidKeyStore` AES-256-GCM encryption and wiped cached PII via `clearSensitiveUserSession()` across all sign-out flows (`MainActivity.kt:263,425,446,919`). |
| Uncontrolled Cloud/Device Backups | `app/src/main/AndroidManifest.xml` | 26 | App manifest allowed automatic backup extraction and lacked DataStore/SharedPreferences exclusions. | Medium | Fixed | Set `android:allowBackup="false"` and added `backup_rules.xml` + `data_extraction_rules.xml` excluding `datastore/`, `sharedpref/`, and `database/`. |
| Missing Transport Security Policy | `app/src/main/AndroidManifest.xml` | 29 | App relied on implicit platform defaults without explicit network security configuration prohibiting cleartext HTTP traffic. | Medium | Fixed | Added `app/src/main/res/xml/network_security_config.xml` enforcing `cleartextTrafficPermitted="false"` globally with system CA validation. |
| Sensitive PII & Token Logging | `app/src/main/java/com/example/security/SafeLogger.kt` | 16 | Raw `android.util.Log` calls across auth and error handlers risked logging emails, provider metadata, phone numbers, or URL query credentials. | Medium | Fixed | Replaced direct `Log` calls with `SafeLogger`, redacting emails, phones, coordinates, and `apikey`/`token`/`secret` query parameters, plus stripping debug logs via R8 in `app/proguard-rules.pro`. |
| Unauthenticated / Unbounded Geocoding Endpoints | `backend/server.js` | 92 | Geocoding lookup lacked centralized authentication, per-user throttling, coordinate bounds enforcement, and query sanitization. | High | Fixed | Enforced Firebase ID Token Bearer verification (`server.js:49-68`), 60 req/min sliding-window rate limits per UID (`server.js:24-34`), Uzbekistan bounding-box validation (`37.0..45.6`, `56.0..73.2`), and control-character sanitization (`server.js:44-47`). |

### Safeguards Verified
| Area | File | How It's Protected |
|---|---|---|
| Client vs. Server Credential Separation | `.env.example`, `backend/.env.example` | Only the package- and SHA-restricted client MapKit SDK key belongs in `BuildConfig.YANDEX_MAPKIT_API_KEY`; HTTP Geocoder keys remain exclusively in backend `process.env.YANDEX_GEOCODER_SERVER_API_KEY`. *(Requires Follow-Up: configure real keys and Yandex Dashboard package/SHA restrictions before store release.)* |
| Encrypted Session Hygiene | `app/src/main/java/com/example/MainActivity.kt` | `ON_START` verifies the cached Firebase user via `getIdToken(false)` and triggers sign-out + `clearSensitiveUserSession()` on disabled or revoked accounts (`MainActivity.kt:156-169`). |
| Release Build Hardening | `app/build.gradle.kts`, `app/proguard-rules.pro` | Enabled `isMinifyEnabled = true` and `isShrinkResources = true` for `release` builds with obfuscation and `android.util.Log.v/d/i` stripping. |

## PoC Verification

### Unauthenticated Geocoding & Bounding-Box Bypass Attempt on Backend Proxy

#### Summary
| Field | Value |
|---|---|
| Issue Type | Missing Authentication & Coordinate Bounds Validation |
| Impact | High |
| Affected File | `backend/server.js:92` |
| Test Scenario | `GET /api/v1/geocode/reverse?lat=51.5074&lon=-0.1278` without an `Authorization: Bearer <token>` header, and `validateUzbekistanCoords("51.5074", "-0.1278")` |

#### How It Was Fixed
The backend geocoding proxy verifies every caller's Firebase ID Token against Google `tokeninfo` (`aud`/`azp` bound to the GREENLEAF Firebase project), enforces a per-UID sliding rate limit (60 requests/minute), sanitizes string queries, and rejects coordinates outside Uzbekistan (`lat 37.0..45.6`, `lon 56.0..73.2`).

#### Step-by-Step Trace
| Step | What Happens in the Code | Outcome |
|---|---|---|
| 1 | Request reaches `createServer()` HTTP handler (`backend/server.js:80`) | Route `/api/v1/geocode/reverse` matched |
| 2 | `verifyFirebaseBearerToken(req.headers.authorization)` inspects header (`backend/server.js:92`) | Missing Bearer token returns `null`; server responds HTTP `401` (`Authentication required`) |
| 3 | Even for authenticated callers, `validateUzbekistanCoords(51.5074, -0.1278)` runs (`backend/server.js:146`) | Fails `lat` / `lon` range check at line `40`; returns `null` -> HTTP `400` without touching upstream geocoder |

#### Conclusion
**Fix Verified** - Verified by automated tests (`node --test backend/server.test.js`, 4/4 passing) and compiled APK DEX inspection showing zero upstream HTTP geocoder calls in the client app.

### Plaintext PII Persistence & Unredacted Diagnostic Logging in Client

#### Summary
| Field | Value |
|---|---|
| Issue Type | Cleartext Sensitive Data Storage & Sensitive Information in Logs |
| Impact | High |
| Affected File | `app/src/main/java/com/example/security/SecurePiiCipher.kt:31` & `app/src/main/java/com/example/security/SafeLogger.kt:16` |
| Test Scenario | Persist `+998901234567` and `SavedAddress(latitude = 41.3455, longitude = 69.2846)`, inspect ciphertext, call `clearSensitiveUserSession()`, and pass emails/phones/coordinates/`?apikey=SECRET123` into `SafeLogger.sanitize()` |

#### How It Was Fixed
`UserPreferencesStore` encrypts all sensitive fields with `AndroidKeyStore` AES-256-GCM before saving to DataStore and removes all encrypted user session entries on sign-out, while `SafeLogger.sanitize()` strips PII and URL credentials from logs.

#### Step-by-Step Trace
| Step | What Happens in the Code | Outcome |
|---|---|---|
| 1 | `UserPreferencesStore.saveVerifiedPhone` / `saveSavedAddresses` encodes payload via `SecurePiiCipher.encrypt()` (`UserPreferencesStore.kt:121,160`) | Output starts with `enc:v1:` AES-256-GCM ciphertext (`901234567` absent from stored string) |
| 2 | Sign-out invokes `clearSensitiveUserSession()` (`UserPreferencesStore.kt:135-148`) | All phone, address, cart, search, and consent DataStore keys removed (`null` / empty verified in test) |
| 3 | Diagnostic strings pass through `SafeLogger.sanitize()` (`SafeLogger.kt:16-23`) | Email, phone, coordinates, and `apikey=`/`token=` parameters replaced with `[REDACTED_*]` placeholders |

#### Conclusion
**Fix Verified** - Verified by Android Robolectric tests (`./gradlew :app:testDebugUnitTest`, 19/19 tests passing) including live encryption round-trips, session wipe checks, and map gesture verification.
