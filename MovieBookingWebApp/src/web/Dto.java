package web;

import db.Database;
import json.Json;
import model.Booking;
import model.Movie;
import model.Show;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Maps domain model objects to plain Map/List structures for JSON output. */
public final class Dto {
    private Dto() {}

    public static Object movie(Movie m) {
        return Json.obj(
                "id", m.getId(),
                "title", m.getTitle(),
                "genre", m.getGenre(),
                "language", m.getLanguage(),
                "durationMinutes", m.getDurationMinutes(),
                "durationFormatted", m.getDurationFormatted(),
                "rating", m.getRating(),
                "description", m.getDescription()
        );
    }

    public static List<Object> movies(List<Movie> movies) {
        return movies.stream().map(Dto::movie).collect(Collectors.toList());
    }

    public static Object show(Show s, Database db) {
        int booked = db.getBookedSeats(s.getId()).size();
        return Json.obj(
                "id", s.getId(),
                "movieId", s.getMovieId(),
                "screenName", s.getScreenName(),
                "date", s.getDate(),
                "time", s.getTime(),
                "price", s.getPrice(),
                "rows", s.getRows(),
                "cols", s.getCols(),
                "totalSeats", s.getTotalSeats(),
                "bookedCount", booked,
                "availableCount", s.getTotalSeats() - booked
        );
    }

    public static List<Object> shows(List<Show> shows, Database db) {
        return shows.stream().map(s -> Dto.show(s, db)).collect(Collectors.toList());
    }

    public static Object showWithSeats(Show s, Database db) {
        Set<String> booked = db.getBookedSeats(s.getId());
        Object base = show(s, db);
        @SuppressWarnings("unchecked")
        var map = (java.util.Map<String, Object>) base;
        map.put("bookedSeats", booked.stream().sorted().collect(Collectors.toList()));
        Movie movie = db.getMovieById(s.getMovieId()).orElse(null);
        if (movie != null) {
            map.put("movieTitle", movie.getTitle());
        }
        return map;
    }

    public static Object booking(Booking b, Database db) {
        Show show = db.getShowById(b.getShowId()).orElse(null);
        Movie movie = show != null ? db.getMovieById(show.getMovieId()).orElse(null) : null;
        return Json.obj(
                "id", b.getId(),
                "showId", b.getShowId(),
                "movieTitle", movie != null ? movie.getTitle() : "(removed)",
                "showDate", show != null ? show.getDate() : "",
                "showTime", show != null ? show.getTime() : "",
                "screenName", show != null ? show.getScreenName() : "",
                "customerName", b.getCustomerName(),
                "customerEmail", b.getCustomerEmail(),
                "customerPhone", b.getCustomerPhone(),
                "seatIds", b.getSeatIds(),
                "totalPrice", b.getTotalPrice(),
                "timestamp", b.getTimestamp(),
                "status", b.getStatus()
        );
    }

    public static List<Object> bookings(List<Booking> bookings, Database db) {
        return bookings.stream().map(b -> Dto.booking(b, db)).collect(Collectors.toList());
    }

    public static Object error(String message) {
        return Json.obj("error", message);
    }
}
