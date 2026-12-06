# Technical Review — Family Tree (Android)

**Scope:** full source review of the AI Studio export (Kotlin 2.2, Compose BOM 2024.09, Room 2.7,
AGP 9.1, minSdk 24 / targetSdk 36): architecture, data integrity, privacy, UX, build and release.

## Verdict

A good-looking, well-scoped app with a sensible stack (single-activity Compose, Room, ViewModel +
StateFlow) and a thoughtful privacy feature (per-profile export redaction). However, v1.0 had
**several data-integrity bugs that silently corrupt or destroy a user's family records**, it could
not be built outside AI Studio, and it bundled several large SDKs it never used. For an app whose entire value
is the user's hand-entered records, those had to be fixed before anything else.

| Area | v1.0 | v1.1.0 |
| --- | --- | --- |
| Data integrity | ❌ Critical issues | ✅ Fixed, covered by tests |
| Privacy & security | ⚠️ Mostly good | ✅ Good |
| UX & correctness | ⚠️ Several bugs | ✅ Fixed |
| Build / CI | ❌ Not buildable outside AI Studio | ✅ GitHub Actions APK |
| Tests | ❌ Template only | ✅ Unit + Robolectric/Room tests |

---

## Findings and fixes

### Critical — data loss or corruption

1. **Import re-linked relatives to the wrong people.** Imported records got new auto-generated ids,
   but kept the *sender's* `fatherId` / `motherId` / `spouseId`. Those ids pointed at whoever happened
   to have that id locally, grafting strangers into your tree.
   → `FamilyTreeRepository.importMembers` now inserts in one transaction, builds an old→new id map
   and rewrites every link; links to people outside the package are dropped.
2. **"Restore Sample Family" wiped the whole tree with one tap**, no confirmation.
   → Confirmation dialog stating how many relatives will be deleted and suggesting a backup.
3. **`fallbackToDestructiveMigration()`** would erase every record on the first schema change in a
   future update. → Removed (downgrade-only fallback), schema export enabled (`app/schemas`) so real
   migrations can be written.
4. **Deleting a person left dangling references** (children's parent ids, partner's spouse id).
   → Delete now clears all references in the same transaction.
5. **Sample data reappeared after deleting everyone.** The ViewModel re-seeded whenever the table was
   empty, in addition to the DB `onCreate` seed (which also raced it). → Seed only once, on DB creation.

### High — correctness

6. **Spouse links were one-directional.** Setting A↔B updated only A; remarrying left B pointing at A.
   → Save is transactional and keeps spouse links symmetric.
7. **Parent pickers allowed cycles** (you could make your own grandchild your father).
   → Self and all descendants are excluded from the father/mother pickers.
8. **Ages were computed against a hard-coded year 2026** and ignored month/day.
   → Real date math against today (minSdk-24 safe, no desugaring needed).
9. **No validation** on dates or email; "1990-02-30" or "abc" were accepted.
   → Inline validation: real calendar dates (or a bare year), no future birth dates, death after birth,
   basic email format.
10. **Export preview could be stale**: it was recomputed right after a DB write, before Room emitted
    the new rows. → Export is now a reactive `combine` of live records + options, computed off the
    main thread.
11. **Sharing a large tree could crash** (`TransactionTooLargeException`): the whole export was put in
    `EXTRA_TEXT`. → Shared as a real `.json`/`.txt` file via `FileProvider` (text inline only when small).
12. **Store "Order" button never opened the store**: it only showed a "Redirecting…" toast.
    → Opens the store URL (graceful fallback if no browser). Also fixed the "20% OFF OFF" label.

### Medium — UX

13. **Zoom on the tree canvas** scaled the drawing but not the scroll area, so zoomed-in edges were
    unreachable. → Scroll container is sized to the scaled tree.
14. **Tree layout ignored parentage**: each row was in DB order, so siblings scattered and branches
    crossed. → Rows are ordered by parents' positions (barycentre heuristic).
15. **Generation filter only offered I–III**, hiding Gen IV+ which the app itself creates.
    → Chips are generated from the generations present.
16. **Import required copy-pasting raw JSON.** → "Choose .json file…" picker (5 MB cap) plus paste.
17. Adding a child now pre-fills both parents (the selected parent and their spouse).
18. Empty-state message distinguishes "empty tree" from "no matches for this filter".

### Privacy & policy

19. **Gender-based targeting**: viewing any female profile switched the store banner to recipes.
    That's a stereotype and overrode the user's own choice. → Removed; only a child's profile nudges
    the book shelf toward kids' titles.
20. **Developer analytics panel was visible to end users** ("User Activity & Demographics").
    → Shown in debug builds only.
21. Import is bounded (5 000 records, 5 MB) and validates the package shape.
22. Exported share files live in a dedicated cache folder, are overwritten per export, and are the
    only path exposed by the `FileProvider`.

### Build, dependencies, release

23. **Not buildable outside AI Studio**: debug signing required a git-ignored `debug.keystore`, release
    signing required env vars, and no Gradle wrapper was included.
    → Committed a public debug-only key for consistent CI signing; release signing is optional and
    driven by CI secrets; CI generates the wrapper.
24. **Unused SDKs removed**: Firebase AI, App Check (reCAPTCHA + debug), Retrofit, OkHttp, Moshi
    (+ codegen), Coil, Navigation, Secrets and Google Services plugins. Nothing referenced them. As a
    side effect the app no longer requests network access at all, which matches its privacy pitch.
25. Release builds now use R8 minify + resource shrinking.
26. `versionCode` comes from the CI run number so every CI APK is an upgrade.
27. GitHub Actions: builds the APK on every push/PR, runs unit tests in a parallel job, attaches APKs
    to a GitHub Release on `v*` tags.

---

## Recommendations not yet implemented

- **Photos**: avatars are presets only; real photos (Photo Picker, stored in app files) would add a lot.
- **Encryption at rest**: records include phone, address and blood group. Consider SQLCipher or
  Jetpack Security for the DB, and an optional app lock (BiometricPrompt).
- **Auto-backup**: Android backup is enabled (good for phone changes); document it in a privacy
  policy and consider excluding the DB if you add encryption.
- **Localisation**: all strings are hard-coded in Kotlin; move them to `strings.xml` (Urdu/Arabic
  would suit the store's audience; RTL is already declared).
- **Accessibility**: several decorative icons and the canvas lack content descriptions; add
  TalkBack semantics to tree nodes.
- **Large files**: `EcomBanner.kt` (≈770 lines) and `AddEditMemberDialog.kt` (≈680 lines) should be
  split; a form-state holder would make the add/edit dialog testable.
- **Dependency injection** (Hilt) once the graph grows beyond one repository.
- **Relationships**: a single `spouseId` can't model remarriage history or step/adoptive parents.
- **Instrumented UI tests** for add/edit/import flows on an emulator in CI.

---

# v1.2.0 — second review: product and engineering

App ID is now **`com.hikmat.familytree`** (Kotlin package renamed to match). It is permanent once
published on the Play Store.

## Done

| # | Issue | Change |
| --- | --- | --- |
| 1 | Importing the same file twice duplicated everyone | Each person has a permanent `uuid` (DB v1→v2 migration, tested). Import updates existing people, never erases local details with redacted blanks, matches old v1.0 files by name + DOB |
| 2 | Generation was typed by hand and could contradict the tree | Derived from parent links (spouses without parents follow their partner); only top-of-tree people pick it. Cycle-safe |
| 3 | Rotating mid-form lost everything; open profile lost on process death | Form uses `rememberSaveable`; profile/search/filter kept in `SavedStateHandle` |
| 4 | Auto-generated app ID | `com.hikmat.familytree` |
| 5 | No undo after delete | Snackbar **Undo** restores the person and every link to them |
| 6 | First launch showed a fake family to delete | Onboarding: Add yourself / Import a relative's file / Explore demo (removable) |
| 7 | No relationship finder | "How are we related?" with English + Urdu terms (Dada/Nana, Chacha/Taya by age, Phuphi, Mamu, Khala, cousins by side, Sasur, Bahu, Damad, Devar/Jeth, Bhabhi…) |
| 8 | No reminders | Upcoming birthdays and death anniversaries card; Hijri dates on profiles |
| 9 | Preset avatars only | Photo Picker, EXIF-rotated, downscaled, private storage, orphan cleanup, backed up |
| 10 | Export wasn't printable | Printable PDF: landscape tree page + privacy-filtered detail pages (default format) |
| 11 | Clunky sharing | Opens `.json` files from WhatsApp/Gmail/Files; import shows "Ready to import N people" before merging |
| 13 | Shopping banner always on screen | Slim, dismissible strip; full catalogue in a sheet on tap; hidden on an empty tree |
| 15 | Hard-coded colours in dark mode | Privacy colours use theme roles; light/dark screenshots checked in CI |
| 16 | Accessibility | Each tree card is one TalkBack stop: "Maya Pendelton, born 2002, daughter of Robert and Clara" |
| 17 (part) | One ViewModel ran tree + store | Store state moved to `StoreViewModel` |
| 19 | O(n²) connector lookups | Indexed by id; layout shared with the PDF renderer |
| 20 (part) | Sensitive data unprotected | Optional fingerprint/PIN app lock (re-locks after 1 min in background) |
| 21 | Thin tests | 30+ unit/Robolectric tests (merge, undo, migration, relationships, dates), screenshot tests, and emulator tests in CI (app launch, PDF rendering, Hijri) |

Also fixed: editing a profile used to replace its identity (now `copy()` keeps the uuid); redacted
exports wrote "N/A" as a birth year; the privacy text promised photos were exported (they never are);
explicit backup rules (records, photos, settings; never exports).

## Deliberately not done yet (and why)

- **Urdu translation of the whole UI (14)**: ~250 strings to move into `strings.xml` plus a reviewed
  Urdu translation. A half-translated app is worse than an English one, so it should be done in one
  pass with a native-speaker review.
- **Multiple marriages, step/adoptive parents (12)**: needs a new `marriages` table and typed
  parent links: a data-model change best designed with you before users have large trees.
- **Database encryption (20)**: SQLCipher plus migrating existing plain databases; the app lock
  covers casual access for now.
- **Navigation Compose rewrite and typed enums (17, 18)**: internal refactors with no visible
  benefit today; worth doing alongside the next big feature.
