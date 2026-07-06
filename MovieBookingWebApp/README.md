# CineBook Web — Movie Ticket Booking (HTML/CSS/JS frontend + Java backend)

Same booking system as the desktop version, rebuilt as a web app:
a vanilla HTML/CSS/JS single-page frontend talking to a Java REST API backend.

## Requirements

- JDK 17+ (tested on JDK 21).
- No external libraries, frameworks, or build tools needed. No `npm install`,
  no Maven/Gradle, no application server — just `javac` and `java`.

## How to run

From the `MovieBookingWebApp` folder:

```bash
javac -d bin $(find src -name "*.java")
java -cp bin Main
```

Then open **http://localhost:8080** in your browser.

To use a different port: `java -cp bin Main 9090`.

Data persists in the `data/` folder between runs (created automatically).

## Project layout

```
MovieBookingWebApp/
  src/
    Main.java                entry point — starts com.sun.net.httpserver.HttpServer
    model/                   Movie, Show, Booking (plain data classes)
    db/Database.java         DAO-style persistence layer (see note below)
    json/Json.java           tiny dependency-free JSON reader/writer
    web/
      ApiHandler.java        routes /api/* requests
      Dto.java                converts model objects -> JSON-friendly maps
      HttpUtil.java           request/response helpers
      StaticFileHandler.java  serves the frontend files
  public/                    the whole frontend
    index.html
    styles.css
    app.js
  data/                      movies.db / shows.db / bookings.db (created at runtime)
```

## REST API

| Method | Path                              | Description                          |
|--------|------------------------------------|---------------------------------------|
| GET    | `/api/movies`                     | list all movies                       |
| GET    | `/api/movies/{movieId}/shows`     | showtimes for a movie                 |
| GET    | `/api/shows/{showId}`             | show details + which seats are booked |
| GET    | `/api/bookings`                   | all bookings (most recent first)      |
| POST   | `/api/bookings`                   | create a booking (see body below)     |
| POST   | `/api/bookings/{id}/cancel`       | cancel a booking, frees its seats     |

**POST /api/bookings body:**
```json
{
  "showId": "S1",
  "name": "Jordan Rivera",
  "email": "jordan@example.com",
  "phone": "555-123-4567",
  "seats": ["A1", "A2"]
}
```
Returns `201` with the booking on success, `409` if a seat was booked by
someone else in the meantime, `400` for validation errors.

## Why no framework (Spring Boot, etc.) or SQL database driver?

This was built in a sandboxed environment whose network egress only allows a
fixed list of hosts (pypi, npm, github source, apt) — not Maven Central or
the CDNs that serve Spring Boot / SQLite JDBC / Gson jars. Rather than leave
you with a half-working app, I built it with **only what ships in the JDK**:

- `com.sun.net.httpserver.HttpServer` instead of Spring/Tomcat.
- A ~150-line hand-rolled JSON reader/writer (`json/Json.java`) instead of Gson/Jackson.
- Structured flat files instead of SQLite, behind a DAO class.

Everything is isolated behind clean interfaces, specifically so you can swap
each piece out with zero ripple effect once you're running this outside the
sandbox and have normal internet access:

- **Real database**: replace the file I/O inside `db/Database.java` with
  JDBC calls (add `sqlite-jdbc-x.x.x.jar` to the classpath, or MySQL/Postgres
  driver + connection string). No other file needs to know.
- **Real web framework**: if you want Spring Boot later, `ApiHandler`'s
  routing logic maps almost 1:1 onto `@GetMapping`/`@PostMapping` controller
  methods — the DAO and DTO layers can be reused as-is.
- **Real JSON library**: swap `json.Json.write/parse` calls for
  Gson/Jackson equivalents; the DTOs already return plain Maps/Lists, which
  both libraries serialize natively.

## Notes on the frontend

- Pure vanilla JS, no build step — open `public/app.js` and it's all there.
- Talks to the backend only via `fetch()` calls to the REST endpoints above.
- Same dark "cinema marquee" visual style as the desktop version, but
  responsive down to mobile widths.
- All user-generated text is HTML-escaped before rendering (`escapeHtml` in `app.js`).

## Ideas for extending it

- Add HTTPS (JDK's `HttpsServer` + a keystore) if deploying beyond localhost.
- Add simple session/auth so "My Bookings" only shows a signed-in user's bookings.
- Add server-side pagination once the bookings list grows large.
- Add a small admin page to add/edit movies and showtimes via the API.
