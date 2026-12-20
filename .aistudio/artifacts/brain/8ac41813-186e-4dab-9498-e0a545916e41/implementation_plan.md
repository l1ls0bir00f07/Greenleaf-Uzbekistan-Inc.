# GREENLEAF — Google Play Readiness, Scroll Fluidity & Rounded Iconography

This upgrade prepares the GREENLEAF mobile application and backend service for Google Play submission, removes vertical scroll micro-lags while preserving real layered Liquid Glass, and updates all application iconography to a cohesive, soft-edged Rounded visual language.

## User Review & Critical Decisions

> [!IMPORTANT]
> All core scope decisions below reflect your confirmed choices. Two additional Google Play readiness proposals are highlighted at the end of Section 3 for your confirmation when approving this plan.

- **Google Play Compliance & Deletion Scope (Confirmed)**: Implement an in-app **Delete Account** workflow inside Profile alongside public Google Play compliance pages (`Privacy Policy`, `Terms of Use`, and `Account Deletion` instructions/status) served directly by the backend.
- **Iconography Overhaul (Confirmed)**: Replace all sharp `Filled` and `Outlined` icons across the entire application—including navigation, headers, product cards, filters, profile rows, maps, and admin panels—with Material `Rounded` icons set inside soft rounded containers.
- **Scroll Smoothness & Liquid Glass (Confirmed)**: Keep live translucent Liquid Glass refraction while optimizing backdrop sampling cadence, Compose list recycling, and image memory sizing so vertical and horizontal flings stay smooth.

---

## 1. Overview & Core Concept

- **What It Delivers**:
  1. Full **Google Play Developer Policy alignment** across app metadata, runtime permissions, data safety disclosures, in-app account & PII deletion, and public web legal/deletion endpoints hosted on Render.
  2. **Silky-smooth scrolling** across Home, Catalog, Favorites, Cart, and Profile screens without sacrificing the layered Liquid Glass aesthetic.
  3. **Soft, eye-friendly Rounded icons** throughout every toolbar, card, sheet, and navigation control.
- **Target Audience**: End customers shopping on Android devices in Uzbekistan, store administrators, and Google Play app reviewers validating privacy and account-management requirements.

---

## 2. User Experience & Visual Design

### Rounded Iconography & Visual Polish
- **Uniform Icon Geometry**: Every navigation icon, top bar action (Admin, Notifications, Favorites, Cart), search magnifier, filter icon, quantity stepper (`+` / `−`), address pin, and profile menu icon switches to Material `Rounded` (`AutoMirrored.Rounded` for directional arrows and exit icons).
- **Soft Icon Containers**: Menu rows, action triggers, and card badges use soft squircle (`12dp–16dp`) or circular pill backings with subtle tonal contrast, eliminating harsh geometric corners while maintaining strict `48dp` minimum touch targets.

### Account Deletion Flow (In-App & Web)
1. In **Profile**, a dedicated **Account & Data Deletion** row sits cleanly below Privacy Policy and above Sign Out.
2. Tapping it opens a confirmation dialog explaining in Russian and Uzbek exactly which records are deleted immediately (profile, verified phone cache, saved addresses, cart, favorites, notifications) and how historical order receipts are handled.
3. Confirming deletion clears user-owned cloud records, wipes local AES-encrypted preferences, deletes the authentication account (prompting a quick recent sign-in check if Firebase requires re-authentication), and returns cleanly to the Login screen with a confirmation notice.
4. On the backend, Google Play reviewers and users visiting `/privacy-policy`, `/terms`, or `/account-deletion` see bilingual RU/UZ legal pages matching the in-app texts, plus authenticated self-service account deletion support.

### Smooth Liquid Glass Scrolling
- Floating headers, search bars, and the bottom navigation capsule retain live frosted blur over scrolling products.
- While the user actively flings through long product lists, backdrop capture avoids redundant every-millisecond full-screen RenderEffect passes and upgrades cleanly to crisp settled blur when motion slows, eliminating frame hitches on mid-range Android devices.

---

## 3. Key Product Decisions & Proposals

- **Decision 1: Scroll-Paced Liquid Glass Rendering**
  - *Chosen Approach*: Keep real `GraphicsLayer` backdrop blur active on Android 12+ while throttling scroll-driven capture cadence during fast motion, adding `contentType` keys to lazy lists, hoisting remembered styles/brushes, and capping off-screen image decode dimensions.
  - *Why*: Eliminates main-thread and GPU RenderNode bottlenecks during rapid vertical swipes while preserving genuine frosted refraction behind floating bars.
  - *Alternatives Considered*: Disabling live blur during scroll (rejected to honor keeping full Liquid Glass fidelity).

- **Decision 2: Dual In-App + Web Account Deletion Architecture**
  - *Chosen Approach*: Perform atomic owner-scoped cleanup of user subcollections (`cart`, `favorites`, `notifications`), user profile cleanup, local encrypted session wipe, and Firebase Auth deletion inside the app, complemented by public policy & deletion endpoints on the Node backend.
  - *Why*: Google Play strictly rejects account-based apps unless both an in-app deletion path and a public web deletion/privacy URL exist.

- **Proposal A *(For Your Confirmation)*: Safe Handling of Historical Orders on Deletion**
  - *Recommendation*: Because delivery orders already placed may require accounting/courier records, anonymize personal identifiers or keep historical order records separated rather than failing deletion if orders exist, and explicitly protect the primary `SUPER_ADMIN` owner account from accidental self-deletion.

- **Proposal B *(For Your Confirmation)*: Public Data Safety Summary & Release Checklist Endpoint**
  - *Recommendation*: Add a clean `/data-safety` informational section inside `/privacy-policy` on the backend summarizing collected fields (phone, delivery coordinates, order history) and confirming zero ad-SDK tracking, making Play Console form completion effortless.

---

## 4. Technical Architecture & Data Strategy

```
┌──────────────────────────────────────────────────────────────────────────┐
│                       GREENLEAF Android Client                           │
│                                                                          │
│  ┌──────────────────────┐   ┌─────────────────────────────────────────┐  │
│  │ Rounded Design Layer │   │ Scroll-Paced Liquid Glass & Lazy Lists  │  │
│  │ • Icons.Rounded.*    │   │ • Paced GraphicsLayer backdrop signal   │  │
│  │ • Soft squircle/pill │   │ • contentType + stable keys + decode cap│  │
│  └──────────────────────┘   └─────────────────────────────────────────┘  │
│                                                                          │
│  ┌────────────────────────────────────────────────────────────────────┐  │
│  │ Profile Account Deletion Flow                                      │  │
│  │ • Confirm modal (RU/UZ) → Owner Firestore cleanup → Local AES wipe │  │
│  │ → Firebase Auth user.delete() (handles re-auth prompt cleanly)     │  │
│  └────────────────────────────────────────────────────────────────────┘  │
└───────────────────────────────┬──────────────────────────────────────────┘
                                │ HTTPS + Firebase ID Token
                                ▼
┌──────────────────────────────────────────────────────────────────────────┐
│                 GREENLEAF Production Backend (Render)                    │
│                                                                          │
│  Public Google Play Web Routes          Authenticated API Routes         │
│  • GET /health  ({"status":"ok"})       • GET /api/v1/geocode/forward    │
│  • GET /privacy-policy (RU/UZ + Data)   • GET /api/v1/geocode/reverse    │
│  • GET /terms (RU/UZ 20 sections)       • POST /api/v1/account/delete-   │
│  • GET /account-deletion                  request (token-verified log)   │
└──────────────────────────────────────────────────────────────────────────┘
```

### Interactive Component & State Mapping
- **Rounded Icon Migration**: Every screen and reusable component imports Material `Rounded` / `AutoMirrored.Rounded` vectors without breaking any existing accessibility descriptions, `48dp` minimum touch targets, or `testTag` identifiers.
- **Scroll Optimization Pipeline**:
  - `ObserveScrollForBackdrop` filters micro-deltas and paces updates during active flings so `LiquidGlassSurface` draws smoothly without re-allocating brushes or triggering full layout passes.
  - Vertical and horizontal lists in Home, Catalog, Favorites, Cart, and Product Details receive explicit `contentType` tags, memoized row groupings, and right-sized image requests.
- **Backend Public Play Pages & Security**:
  - All HTML served by `/privacy-policy`, `/terms`, and `/account-deletion` uses static escaped templates with strict Content-Security-Policy (`script-src 'none'`), `X-Frame-Options: DENY`, and `X-Content-Type-Options: nosniff` so no user input can ever be reflected unescaped.
  - Authenticated deletion support verifies Firebase ID tokens via `verifyFirebaseBearerToken` and logs only redacted non-PII events.
