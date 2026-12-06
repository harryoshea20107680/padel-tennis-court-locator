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
```

- **View:** inflates XML layouts, reads widget input, registers Activity Result callbacks, handles Android lifecycle and renders results.
- **Presenter:** owns screen decisions and state, interprets input and picker results, calls the shared store, and instructs the concrete View to render or navigate.
- **Model:** represents court data, validates domain rules and provides the store abstraction with memory and JSON implementations.
- **Application infrastructure:** `MainApp` initialises Timber and the shared JSON store exposed through `AppData`.

### Why these responsibilities are separated

| Screen | View responsibility | Presenter responsibility |
| --- | --- | --- |
| Home | Buttons, count display and Intents | Navigation requests and saved-court count |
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
│   │   └── PadelCourtJSONStore.kt
│   ├── helpers/
│   │   └── FileHelpers.kt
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

2. Open the project in **Android Studio** and sync Gradle.

3. Start an emulator or connect an Android device running **Android 11 (API 30) or newer**.

4. Run the `app` configuration.

The app stores saved courts in local storage.