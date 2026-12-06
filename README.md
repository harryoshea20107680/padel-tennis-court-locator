# Padel Tennis Court Locator

An Android app built with **Kotlin** to record, browse, search, edit and delete padel tennis courts. Developed as a Mobile App Development project.

## Project Overview

The current app supports:

- **Add courts** with a name, address, optional website, indoor/outdoor setting, and number of courts (1–10).
- **View courts** in a scrollable RecyclerView with a saved court count.
- **Search** saved courts by name, with live filtering.
- **Edit** a court by tapping its row.
- **Delete** a court by long pressing its row, then confirming deletion.
- **Save data locally** in a JSON file that persists across app restarts.
- **Attach images** using the Android document picker.
- **Select court locations** using OpenStreetMap and save the coordinates and zoom.
- **Browse courts on a map** with selectable markers, court details, and direct access to editing.
- **Validate court input** before creating or updating a court.
- **Back up and restore courts and images** using Cloud Storage for Firebase, while retaining local JSON persistence.


## Architecture — Model-View-Presenter (MVP)

The app follows the concrete View/Presenter approach demonstrated in the module's Placemark MVP lectures. Each screen is an Android Activity with a corresponding Presenter.

```mermaid
flowchart TD
    V[View / Activity] -->|User events| P[Presenter]
    P -->|Render and navigate| V
    P -->|CRUD and retrieval| S[PadelCourtStore]
    M[PadelCourtMemStore] -. implements .-> S
    J[PadelCourtJSONStore] -. implements .-> S
    J --> F[Local JSON file]
    P -->|Create or restore archive| B[BackupHelpers]
    B -->|Replace validated records| S
    B --> I[Local image files]
    P -->|Upload or download ZIP| C[PadelCourtFirebaseStore]
    C --> A[Firebase Authentication]
    C --> Z[Cloud Storage for Firebase]
```

- **View:** inflates XML layouts, reads widget input, registers Activity Result callbacks, handles Android lifecycle and renders results.
- **Presenter:** owns screen decisions and state, interprets input and picker results, calls the shared store, and instructs the concrete View to render or navigate.
- **Model:** represents court data, validates domain rules and provides the store abstraction with memory and JSON implementations.
- **Application infrastructure:** `MainApp` initialises Timber and the shared JSON and Firebase stores exposed through `AppData`.

### Why these responsibilities are separated

| Screen | View responsibility | Presenter responsibility |
| --- | --- | --- |
| Home | Buttons, count display, Intents, confirmation dialogs and progress | Navigation, court count, cloud operation state, backup/restore coordination and outcomes |
| Court editor | Form widgets, image/map launchers, URI permission, errors and previews | Edit state, input interpretation, selected image/zoom, validation feedback and create/update |
| Court list | RecyclerView, adapter, SearchView, dialogs and navigation | Search query, filtering, counts, empty states and confirmed deletion |
| Map picker | OSMDroid rendering, tap events and result Intent | Selected location/title, starting location, zoom decision and stored-court retrieval |
| Map list | Map markers, bounding box, image/detail panel, lifecycle and edit launcher | Valid court selection, camera strategy, empty states and refresh after editing |

A View can display a `PadelCourt`, but does not directly invoke store operations. Android-specific operations stay in the View, even though the lecture example registers some callbacks in the Presenter. This keeps lifecycle and UI library details separate from the decisions made by the Presenter. Concrete View references match the module example and avoid extra interfaces; this means isolated JVM testing of Presenters is less convenient than with View contracts. The Model remains independently testable through its existing store interface.

`CourtLocation` is plain Kotlin data used by the map picker. OSMDroid `GeoPoint` and `Marker` objects remain in Views. The persisted `PadelCourt` schema is unchanged.

[![Architecture diagram](https://gitdiagram.com/diagram-badge.svg)](https://gitdiagram.com/harryoshea20107680/padel-tennis-court-locator?utm_source=readme&utm_medium=badge)

## Project Structure

```text
app/src/main/
├── AndroidManifest.xml
├── java/org/setu/padelcourtlocator/
│   ├── main/
│   │   ├── MainApp.kt
│   │   └── AppData.kt
│   ├── models/
│   │   ├── CourtLocation.kt
│   │   ├── PadelCourt.kt
│   │   ├── PadelCourtStore.kt
│   │   ├── PadelCourtMemStore.kt
│   │   ├── PadelCourtJSONStore.kt
│   │   └── PadelCourtFirebaseStore.kt
│   ├── helpers/
│   │   ├── FileHelpers.kt
│   │   └── BackupHelpers.kt
│   └── views/
│       ├── home/ (MainView, MainPresenter)
│       ├── court/ (CourtView, CourtPresenter)
│       ├── courtlist/ (CourtListView, CourtListPresenter,
│       │               PadelCourtAdapter, OnCourtListener)
│       ├── mappicker/ (MapPickerView, MapPickerPresenter)
│       └── maplist/ (MapListView, MapListPresenter)
└── res/layout/
    ├── activity_main.xml
    ├── activity_add_court.xml
    ├── activity_view_courts.xml
    ├── item_padel_court.xml
    ├── activity_map_picker.xml
    └── activity_map_list.xml
```

## Running the App

1. Clone this repository:

   ```bash
   git clone https://github.com/harryoshea20107680/padel-tennis-court-locator.git
   ```

2. Open the project in **Android Studio**. Follow the Firebase setup below to obtain `app/google-services.json` before syncing Gradle.

3. Sync Gradle, then start an emulator or connect an Android device running **Android 11 (API 30) or newer**.

4. Run the `app` configuration.

The app stores saved courts locally; Firebase authentication is performed on demand when a cloud operation is requested.

## Firebase Cloud Storage

Cloud Storage for Firebase is the sole cloud persistence service. It complements, rather than replaces, `PadelCourtJSONStore`. Local CRUD operations remain available without a network connection. Firebase Authentication provides an anonymous UID without introducing a registration screen.

### Configuration

1. In the [Firebase Console](https://console.firebase.google.com/), create or select a project and register an Android app with package name `org.setu.padelcourtlocator`.
2. Enable the Blaze billing plan and create the default Cloud Storage bucket. Review regional pricing and configure a budget alert (an alert is not a spending cap).
3. In Authentication, enable the Anonymous sign-in provider.
4. In Storage > Rules, publish the contents of the repository's root `storage.rules` file. The file is version controlled, but Git commits do not deploy rules automatically.
5. Download the Android `google-services.json` after creating the bucket and place it in `app/google-services.json`. The configuration is ignored by Git; a fresh clone requires a valid configuration from an authorised project or a separately configured Firebase project before building. Do not commit service-account private keys.
6. Sync Gradle. The Google Services plugin and Firebase Auth/Storage SDKs are configured through the existing version catalogue. Firebase BoM `34.9.0` is pinned to avoid the Kotlin metadata incompatibility encountered with `35.2.0` in this project.

Official references: [Android setup](https://firebase.google.com/docs/android/setup), [Anonymous authentication](https://firebase.google.com/docs/auth/android/anonymous-auth), [Storage upload](https://firebase.google.com/docs/storage/android/upload-files), [Storage download](https://firebase.google.com/docs/storage/android/download-files), [Storage rules](https://firebase.google.com/docs/storage/security).

### Backup format and security

Each anonymous account has one backup object at `users/<uid>/padelCourtsBackup.zip`. The archive contains:

```text
padelCourtsBackup.zip
├── padelCourts.json
└── images/
    └── court-<id> (original image bytes, one per court with an image)
```

The backup JSON uses relative image paths instead of device-specific `content://` or `file://` URIs. The original local records are not changed during backup. The archive includes the actual image bytes; an unreadable image causes backup creation to fail rather than silently omit the image.

Storage rules allow an authenticated user to read and create/update only their own backup path. Uploads must declare `application/zip` and be at most 50 MiB. The application also checks archive size and limits decompressed data to 50 MiB.

### Backup and restore workflow

- **Back Up Courts to Cloud:** confirm replacement of any existing cloud backup. `MainPresenter` snapshots the local collection, `BackupHelpers` creates the ZIP on a worker thread, and `PadelCourtFirebaseStore` uploads it using Firebase Storage.
- **Restore Courts from Cloud:** confirm replacement of all local records. The cloud store downloads a temporary ZIP. `BackupHelpers` validates the archive, checks entry paths and integrity, deserialises court records, extracts images to a new private directory and rebuilds local image URIs. `PadelCourtStore.replaceAll()` preserves IDs; the JSON store atomically replaces the on-disk file before updating its in-memory collection.
- `MainView` displays progress, disables navigation while an operation is in progress, and renders completion/error feedback. The Presenter retains operation state across Activity recreation within the same process. Temporary ZIP files are removed after the operation finishes.

This design reuses the existing Gson schema and store abstraction. Firebase transfer operations are asynchronous, so the cloud store is kept separate from the synchronous CRUD interface. Views do not call Firebase directly.

### Verification procedure

Run the build and JVM unit tests:

```bash
./gradlew assembleDebug testDebugUnitTest
```

`BackupHelpersTest` covers archive creation; `RestoreHelpersTest` covers restoration and rejection of invalid backups. For live Firebase verification on an emulator or device:

1. Create courts with and without images and include a mapped location.
2. Back up the courts. Check the anonymous user and ZIP object in the Firebase Console; inspect the archive contents.
3. Edit or delete a local court, then restore. Verify the original IDs, details, images, map coordinates and count return.
4. Restart the app and confirm that the restored records and images persist. Back up again to verify restored image files can be read.
5. Cancel a confirmation and attempt a restore without network access; confirm that existing local data is not replaced on failure.
6. Rotate the device during an operation and verify that progress and completion feedback remain consistent. Recheck offline CRUD, search and map navigation.

These are verification steps, not a record of successful test execution. Live results depend on the configured Firebase project and device.

### Limitations

- Backups are manual snapshots, not automatic synchronisation. A new backup replaces the previous one; restoring replaces local records, including when the backup contains no courts.
- Anonymous identity is tied to the app installation; clearing app data or reinstalling may make an earlier backup inaccessible. Cross-device account recovery is not implemented.
- Operations are not guaranteed to resume after process termination. Old restored image directories may accumulate; automatic cleanup is not implemented to avoid deleting files still referenced by local records.
- The 50 MiB cap is per backup, not a spending limit. Cloud Storage requires a billing-enabled Firebase project.
