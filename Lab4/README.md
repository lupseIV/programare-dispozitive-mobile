Change log

01 Initial project (Empty Activity)
02 Compose Text component
03 Composable function
04 Layout (Row) & data
05 Layout (Column) & view model
06 State
07 ViewModel & state
08 Navigation & repository
09 List (LazyColumn)
10 Scaffolding
11 Coroutine
12 Remote data source
13 Flow
14 Callback flow & web socket
15 Shared flow
16 Flow as state
17 Room database
18 Data store

---

# Lab 4 – My Books (native Android, Kotlin + Jetpack Compose)

The template above, adapted to the **My Books** domain of labs 1–3.

| Assessment | Where |
|---|---|
| Login page (JWT) | `auth/LoginScreen.kt`, `auth/LoginViewModel.kt`, `auth/data/AuthRepository.kt` |
| List page | `books/ui/list/BooksScreen.kt` – books from `GET /api/books`, cached in Room, pull to refresh, live updates over the websocket |
| Edit page | `books/ui/edit/BookScreen.kt` – create / edit / delete, client + server validation, 409 version conflicts |

**JWT**: the server (`backend/`, copied from lab 3) now issues HS256 JSON Web Tokens (`backend/jwt.go`)
instead of random session ids. The app stores the token in DataStore (no login page when already
logged in), sends it as `Authorization: Bearer <jwt>` (`TokenInterceptor`) and as `/ws?token=`,
skips it once its `exp` claim has passed, and logs out when the server answers 401.

### Run
```
cd backend
go run .              # http://localhost:3000, users from users.json (alice / alice123, bob / bob123)
```
Then run the `app` configuration in Android Studio on an emulator. The app talks to `10.0.2.2:3000`
(the host machine as seen from the emulator); for a physical device set `apiHost=<pc-ip>:3000` in `gradle.properties`.
