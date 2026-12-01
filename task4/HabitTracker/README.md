# HabitTracker

HabitTracker is an Android app built with Kotlin, Jetpack Compose and Material 3.

## Screenshots

| Habits | Habit details | Activity | Weather |
|---|---|---|---|
| ![Habits](screenshots/habits.png) | ![Habit details](screenshots/habit_detail.png) | ![Activity](screenshots/activity.png) | ![Weather](screenshots/weather.png) |

1. **Habits screen** (`screenshots/habits.png`): the "Today" header with "2 of 4 habits completed" and a progress bar, the All / Pending / Done filter chips, and habit cards. Each card shows a checkbox, name, goal, streak and a delete icon. A floating "+" button sits in the corner and the bottom bar highlights "Habits".
2. **Habit details screen** (`screenshots/habit_detail.png`): the habit name with back, edit and delete icons. Below are four stat cards (Current streak, Best streak, Last 30 days %, Total check-ins) and a grid of 30 day cells in rows of seven. Completed days are filled with the primary color and today has an outline.
3. **Activity screen** (`screenshots/activity.png`): a list of logged actions such as `Completed "Read"`, `Deleted "Walk"` and `Restored "Walk"`, each with a date and time, and a "Clear" button at the top. The "Activity" tab is highlighted. Taking this right after a delete and undo shows both the history and the undo feature.
4. **Weather screen** (`screenshots/weather.png`): the "Weather" title, a "Search city" field with a Search button, a current-conditions card for Almaty (large temperature, description, feels like, humidity, wind), a highlighted "For your habits today" tip, and a list of seven forecast rows with date, description, high / low and rain chance. The "Weather" tab is highlighted.

## Architecture (MVVM)

- `model/`: plain Kotlin data classes (`Habit`, `ActivityEntry`, `HabitProgress`), `HabitFilter`, streak calculation (`computeProgress`) and input validation (`validateHabitInput`).
- `data/local/`: Room. `HabitEntity`, `CompletionEntity` (foreign key to the habit, cascade delete) and `ActivityEntity`, plus `HabitDao` and `AppDatabase`.
- `data/HabitRepository.kt`: the only class that touches the DAO. It exposes Room `Flow`s mapped to model classes and suspend functions for add, update, toggle, delete, restore and clear.
- `data/remote/`: the network layer. `WeatherApi` (Retrofit interface with suspend functions for city search and forecast), `WeatherDtos.kt` (data classes matching the JSON responses, plus mappers to app models) and `ApiClient` (Retrofit instance with the Gson converter).
- `data/WeatherRepository.kt`: calls the API through `safeApiCall`, which returns a `Result` and turns network and server failures (`IOException`, `HttpException`) into readable messages. Coroutine cancellation is rethrown, not swallowed.
- `ui/WeatherViewModel.kt`: exposes `StateFlow<WeatherState>` (`Loading`, `Success`, `Error`) and `StateFlow<SearchState>` for city search. The UI never calls Retrofit directly.
- `ui/HabitViewModel.kt`: combines the repository flows and the selected filter into one `HabitUiState` exposed as `StateFlow`. A `SharedFlow` carries one-off messages (snackbars with optional Undo). All user actions are ViewModel methods that run in `viewModelScope`.
- `ui/screens/` and `ui/components/`: stateless composables that receive state and callbacks (state hoisting), with reusable pieces like `HabitCard`, `StatCard`, `FilterRow` and `ConfirmDialog`.
- `navigation/HabitApp.kt`: Navigation Compose graph with three tabs (Habits, Stats, Activity) and detail, add and edit destinations. State is collected with `collectAsStateWithLifecycle()`.

Data flow: UI event, then ViewModel method, then Repository, then DAO writes to Room. Room emits new data through `Flow`, the ViewModel rebuilds `HabitUiState`, and every screen updates by itself. This is why a change on one screen is visible on all the others without refreshing.

Configuration changes: the ViewModel survives rotation, and form fields and dialogs use `rememberSaveable`.

## Running

1. Install Android Studio (Koala or newer) with JDK 17.
2. Clone the repository and choose **File > Open** on the project folder.
3. Wait for Gradle sync (Room's compiler runs through KSP, no extra setup needed).
4. Select an emulator or device running Android 8.0 (API 26) or higher and press **Run**.
5. The Weather tab needs an internet connection (the app declares the `INTERNET` permission). No API key is required.
