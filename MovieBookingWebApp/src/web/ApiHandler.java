package web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import db.Database;
import model.Booking;
import model.Show;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Handles every request under /api/. Simple hand-rolled routing based on
 * path segments and HTTP method — no framework needed since the JDK's
 * built-in HttpServer already gives us everything required.
 *
 * Routes:
 *   GET  /api/movies                     -> list movies
 *   GET  /api/movies/{movieId}/shows     -> shows for a movie
 *   GET  /api/shows/{showId}              -> show details + booked seats
 *   GET  /api/bookings                    -> all bookings
 *   POST /api/bookings                    -> create a booking
 *   POST /api/bookings/{id}/cancel        -> cancel a booking
 */
public class ApiHandler implements HttpHandler {

    private final Database db;

    public ApiHandler(Database db) {
        this.db = db;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            String method = exchange.getRequestMethod();
            String[] parts = HttpUtil.splitPath(exchange.getRequestURI().getPath());
            // parts[0] == "api"

            if ("OPTIONS".equals(method)) {
                exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
                exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET,POST,OPTIONS");
                exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            if (parts.length >= 2 && parts[1].equals("movies")) {
                handleMovies(exchange, method, parts);
            } else if (parts.length >= 2 && parts[1].equals("shows")) {
                handleShows(exchange, method, parts);
            } else if (parts.length >= 2 && parts[1].equals("bookings")) {
                handleBookings(exchange, method, parts);
            } else {
                HttpUtil.sendError(exchange, 404, "Unknown API route");
            }
        } catch (IllegalArgumentException e) {
            HttpUtil.sendError(exchange, 400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            HttpUtil.sendError(exchange, 500, "Internal server error: " + e.getMessage());
        }
    }

    private void handleMovies(HttpExchange exchange, String method, String[] parts) throws IOException {
        if (parts.length == 2 && "GET".equals(method)) {
            HttpUtil.sendJson(exchange, 200, Dto.movies(db.getMovies()));
        } else if (parts.length == 4 && "shows".equals(parts[3]) && "GET".equals(method)) {
            String movieId = parts[2];
            HttpUtil.sendJson(exchange, 200, Dto.shows(db.getShowsForMovie(movieId), db));
        } else {
            HttpUtil.sendError(exchange, 404, "Unknown movies route");
        }
    }

    private void handleShows(HttpExchange exchange, String method, String[] parts) throws IOException {
        if (parts.length == 3 && "GET".equals(method)) {
            String showId = parts[2];
            Optional<Show> show = db.getShowById(showId);
            if (show.isEmpty()) {
                HttpUtil.sendError(exchange, 404, "Show not found: " + showId);
                return;
            }
            HttpUtil.sendJson(exchange, 200, Dto.showWithSeats(show.get(), db));
        } else {
            HttpUtil.sendError(exchange, 404, "Unknown shows route");
        }
    }

    @SuppressWarnings("unchecked")
    private void handleBookings(HttpExchange exchange, String method, String[] parts) throws IOException {
        if (parts.length == 2 && "GET".equals(method)) {
            List<Booking> bookings = new ArrayList<>(db.getAllBookings());
            java.util.Collections.reverse(bookings);
            HttpUtil.sendJson(exchange, 200, Dto.bookings(bookings, db));
            return;
        }

        if (parts.length == 2 && "POST".equals(method)) {
            Map<String, Object> body = HttpUtil.readJsonBody(exchange);
            String showId = str(body, "showId");
            String name = str(body, "name");
            String email = str(body, "email");
            String phone = str(body, "phone");
            List<Object> seatsRaw = (List<Object>) body.get("seats");

            if (showId == null || name == null || email == null || phone == null
                    || seatsRaw == null || seatsRaw.isEmpty()) {
                HttpUtil.sendError(exchange, 400, "Missing required fields (showId, name, email, phone, seats).");
                return;
            }
            if (!email.matches("^[\\w.+-]+@[\\w-]+\\.[a-zA-Z]{2,}$")) {
                HttpUtil.sendError(exchange, 400, "Please provide a valid email address.");
                return;
            }
            Optional<Show> showOpt = db.getShowById(showId);
            if (showOpt.isEmpty()) {
                HttpUtil.sendError(exchange, 404, "Show not found: " + showId);
                return;
            }
            List<String> seats = new ArrayList<>();
            for (Object o : seatsRaw) seats.add(String.valueOf(o));

            double total = seats.size() * showOpt.get().getPrice();
            try {
                Booking booking = db.bookSeats(showId, name, email, phone, seats, total);
                HttpUtil.sendJson(exchange, 201, Dto.booking(booking, db));
            } catch (IllegalStateException e) {
                HttpUtil.sendError(exchange, 409, e.getMessage());
            }
            return;
        }

        if (parts.length == 4 && "cancel".equals(parts[3]) && "POST".equals(method)) {
            String bookingId = parts[2];
            boolean cancelled = db.cancelBooking(bookingId);
            if (cancelled) {
                HttpUtil.sendJson(exchange, 200, Json_ok());
            } else {
                HttpUtil.sendError(exchange, 404, "Booking not found or already cancelled: " + bookingId);
            }
            return;
        }

        HttpUtil.sendError(exchange, 404, "Unknown bookings route");
    }

    private Object Json_ok() {
        return json.Json.obj("ok", true);
    }

    private String str(Map<String, Object> body, String key) {
        Object v = body.get(key);
        if (v == null) return null;
        String s = String.valueOf(v).trim();
        return s.isEmpty() ? null : s;
    }
}
