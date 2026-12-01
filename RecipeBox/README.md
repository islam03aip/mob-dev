# RecipeBox

RecipeBox is an Android app built with Kotlin, Jetpack Compose and Material 3. Recipes come from the free TheMealDB API, accounts use Firebase Authentication and everything that has been loaded or created is stored in Room, so the app keeps working offline.

## Roles

| | Guest | Signed-in user |
|---|---|---|
| Browse categories and search recipes | Yes | Yes |
| Read full recipes (ingredients, instructions, video link) | Yes | Yes |
| Recently viewed list and offline access to loaded recipes | Yes | Yes |
| Favorites with personal notes and ratings | Locked | Yes |
| 7-day meal planner | Locked | Yes |
| Shopping list generated from the plan | Locked | Yes |
| Profile loaded from the server, name editing | Sign-in prompt | Yes |
| Daily recipe idea and meal reminder notifications | No | Yes |

Restricted screens show a "members only" screen with a sign-in button. Restricted actions on a recipe page (save, plan, add to shopping list) send a guest to the sign-in screen. Session state is observed live, so signing out immediately locks these screens again.

## Features

1. **Discover.** Categories and recipes are fetched with Retrofit and cached in Room. Search is debounced, works over everything cached (also offline) and asks the API for new matches. "Surprise me" opens a random recipe. Pull of fresh data happens automatically when the screen is visited (only when the cache is older than its time limit), or manually with Refresh.
2. **Recipe details.** Ingredients, instructions, tags and a video link. Details are cached, so previously opened recipes open offline. Loading, error with Retry, and "showing saved version" states are handled.
3. **Favorites (CRUD).** Save from a recipe, edit a note and a 1 to 5 rating, remove with confirmation.
4. **Meal planner and shopping list (advanced feature).** Schedule a recipe for a day and meal (breakfast, lunch, dinner), change or remove entries, then generate a shopping list from the whole week. Ingredients from several recipes are merged by name, quantities are combined, duplicates already on the list are skipped. Items can be added by hand, checked off, removed, and checked items cleared. Everything is stored per user and works offline.
5. **Authentication.** Sign up, sign in, sign out and password reset email with Firebase Authentication. The session is kept by Firebase across app restarts. Authentication errors (wrong password, existing email, weak password, no network, too many attempts, expired or disabled account) are turned into readable messages.
6. **Profile.** Name, email, verification status, account creation time, last sign-in and user ID are loaded from the Firebase servers when the profile opens, and can be refreshed. The display name can be changed (validated, then saved to the server). Local activity numbers (favorites, planned meals, items left to buy) update live from Room.

## Screenshots

| Discover | Recipe details | Planner | Profile |
|---|---|---|---|
| ![Discover](screenshots/discover.png) | ![Recipe details](screenshots/recipe_detail.png) | ![Planner](screenshots/planner.png) | ![Profile](screenshots/profile.png) |

1. **Discover screen** (`screenshots/discover.png`): the "Discover" title, a "Search recipes" field, the "Surprise me" and "Refresh" buttons, a scrolling row of category chips with one selected, a "Recently viewed" row, and a two-column grid of recipe cards. Each card has a photo, the name and the category. The bottom bar highlights "Discover".
2. **Recipe details screen** (`screenshots/recipe_detail.png`): a large photo, the recipe name, "Category and area" text, "Save to favorites" and "Add to plan" buttons, the ingredient list with quantities, an "Add ingredients to shopping list" button, the instructions and a "Watch video" link. A snackbar such as "Saved to favorites" is visible at the bottom.
3. **Planner screen** (`screenshots/planner.png`): the "Meal planner" title, a "Shopping list" button and seven day cards. Today's card shows planned meals labeled Breakfast, Lunch or Dinner with their recipe names and Open, Change and Remove buttons. Days without meals say "No meals planned". The bottom bar highlights "Planner".
4. **Profile screen** (`screenshots/profile.png`): the "Account (from the server)" card with name, email, verified status, member since, last sign-in and user ID, an "Edit display name" card, the "Your activity" counters, the "Notifications" card with two switches and a "Send me a recipe idea now" button, and a red "Sign out" button.

## Architecture

MVVM with the repository pattern and manual dependency injection (`AppContainer`).

- `model/`: domain classes (`Recipe`, `RecipeDetails`, `FavoriteItem`, `PlanItem`, `ShoppingItem`, `AuthUser`) and `Validation`.
- `data/remote/`: network DTOs (`MealDto`, `CategoryDto`, ...), a custom Gson deserializer that turns TheMealDB's numbered ingredient fields into a list, the Retrofit `MealApi` and `ApiClient`.
- `data/local/`: Room entities, relations (`RecipeFull`, `FavoriteWithRecipe`, `PlanEntryWithRecipe`), DAOs, `AppDatabase` and migrations. Mappers convert entities to domain models.
- `data/`: repositories. `RecipeRepository` (network plus cache), `FavoritesRepository`, `PlannerRepository`, `ShoppingRepository`, `AuthRepository` (Firebase). `safeApiCall` turns network failures into readable errors and never swallows coroutine cancellation.
- `ui/`: one ViewModel per screen exposing `StateFlow` state, plus a `Channel` based event stream for one-off messages and navigation requests. Screens are stateless composables that receive state and callbacks.
- `ui/components/`: reusable composables (`RecipeCard`, `ErrorBanner`, `EmptyState`, `LockedScreen`, `ConfirmDialog`, `PlanDialog`, `HandleEvents`, ...).
- `navigation/RecipeBoxRoot.kt`: Navigation Compose graph with four tabs plus detail, shopping and sign-in destinations, and the access guards.
- `work/`: WorkManager workers, scheduler and notification helper.

State is collected with `collectAsStateWithLifecycle()`. Screens never call Retrofit, Room or Firebase directly.

## Local database

Tables: `categories`, `recipes`, `recipe_details` (1 to 1 with a recipe), `ingredients` (1 to many), `favorites`, `plan_entries`, `shopping_items` and `sync_meta`. Favorites, plan entries and shopping items are keyed by the Firebase user ID, so several accounts on one device never see each other's data. Foreign keys cascade deletes. Recipes are written with `@Upsert` so refreshing never wipes details, favorites or plan entries.

Every screen reads from Room through `Flow`, so a change on one screen (for example adding a meal on the details page) shows up on the others without a manual refresh.

**Synchronization.** `sync_meta` stores when each list was last fetched (categories 24 h, category and search lists 6 h, recipe details 24 h). A fetch is skipped while the cache is fresh and forced by Refresh and Retry. If the network fails, cached data stays visible with a banner.

**Migrations.** The database is at version 2. `MIGRATION_1_2` adds `recipe_details.lastViewedAt`, which powers the "Recently viewed" list. Destructive fallback is not enabled, and schemas are exported to `app/schemas` so future migrations can be verified.

## Notifications and WorkManager

- Two notification channels are created at start-up: "Daily recipe idea" and "Meal plan reminders".
- Android 13+ permission `POST_NOTIFICATIONS` is requested when the user switches a notification on. If it is denied, a message and a shortcut to the system notification settings are shown.
- `DailyRecipeWorker`: periodic (24 h, first run at 09:00) work with a network constraint. It fetches a random recipe, caches it and posts a notification that opens that recipe. Failures retry with exponential backoff up to three attempts. The "Send me a recipe idea now" button runs the same worker once.
- `PlannerReminderWorker`: periodic work at 08:00 that reads today's plan from Room (no network needed) and posts a summary notification. Failures retry with backoff.
- Both are cancelled on sign out. Switch states in the profile come from WorkManager itself.

## Setup

### 1. Create a Firebase project (one time)

1. Open the Firebase console and create a project.
2. Add an **Android app** with the package name `com.example.recipebox`.
3. Download `google-services.json` and place it in the `app/` folder (next to `app/build.gradle.kts`).
4. In **Build > Authentication > Sign-in method**, enable **Email/Password**.

### 2. Run

1. Install Android Studio (Koala or newer) with JDK 17.
2. Open the folder that contains `settings.gradle.kts`.
3. Make sure the Gradle wrapper files exist (`gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`). Copy them from a new Android Studio project if they are missing.
4. Sync Gradle, choose an emulator or device with Android 8.0 (API 26) or higher, and press Run.
