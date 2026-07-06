package db;

import model.Booking;
import model.Movie;
import model.Show;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Persistence layer for the Movie Ticket Booking System.
 *
 * Design note:
 * This class exposes a small DAO-style API (getMovies, getShows, saveBooking, ...)
 * so the rest of the app is completely decoupled from *how* data is stored.
 * Internally it currently persists to structured, pipe-delimited files under /data
 * (movies.db, shows.db, bookings.db) using java.io — this needs zero external
 * dependencies, so the project compiles and runs anywhere a JDK is installed.
 *
 * To swap in a real SQL engine (SQLite, MySQL, PostgreSQL, etc.) later:
 *   1. Add the JDBC driver jar to the classpath.
 *   2. Replace the bodies of the methods below with JDBC calls
 *      (Connection/PreparedStatement/ResultSet).
 *   3. Nothing outside this class needs to change — GUI code only calls
 *      the public methods below.
 */
public class Database {

    private final Path dataDir;
    private final Path moviesFile;
    private final Path showsFile;
    private final Path bookingsFile;

    private final List<Movie> movies = new ArrayList<>();
    private final List<Show> shows = new ArrayList<>();
    private final List<Booking> bookings = new ArrayList<>();

    public Database(String dataDirPath) {
        this.dataDir = Paths.get(dataDirPath);
        this.moviesFile = dataDir.resolve("movies.db");
        this.showsFile = dataDir.resolve("shows.db");
        this.bookingsFile = dataDir.resolve("bookings.db");
        init();
    }

    // ---------------------------------------------------------------
    // Initialization / seeding
    // ---------------------------------------------------------------

    private void init() {
        try {
            Files.createDirectories(dataDir);
            if (!Files.exists(moviesFile) || !Files.exists(showsFile)) {
                seedData();
                persistMovies();
                persistShows();
            } else {
                loadMovies();
                loadShows();
            }
            if (Files.exists(bookingsFile)) {
                loadBookings();
            } else {
                persistBookings();
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to initialize database at " + dataDir, e);
        }
    }

    private void seedData() {
        movies.add(new Movie("M1", "Stellar Horizon", "Sci-Fi", "English", 138, "PG-13",
                "A crew races against time to stop a collapsing star from destroying Earth."));
        movies.add(new Movie("M2", "The Last Recipe", "Drama", "English", 112, "PG",
                "A chef rediscovers her family's legacy through one final dish."));
        movies.add(new Movie("M3", "Midnight Circuit", "Action", "English", 121, "R",
                "An underground street racer is pulled into a heist that spans three cities."));
        movies.add(new Movie("M4", "Paper Moons", "Animation", "English", 98, "U",
                "Two paper airplanes journey across a city to find their way home."));
        movies.add(new Movie("M5", "Silent Verdict", "Thriller", "English", 128, "R",
                "A defense attorney uncovers a conspiracy inside the case she's meant to lose."));

        String[] screens = {"Screen 1", "Screen 2", "Screen 3"};
        String[] times = {"10:30", "14:00", "17:30", "21:00"};
        String[] dates = {"2026-07-06", "2026-07-07", "2026-07-08"};
        double[] prices = {8.50, 10.00, 12.50};

        int counter = 1;
        for (Movie m : movies) {
            for (String date : dates) {
                // Each movie gets 2 showtimes per day on a rotating screen
                for (int t = 0; t < 2; t++) {
                    String time = times[(counter + t) % times.length];
                    String screen = screens[counter % screens.length];
                    double price = prices[counter % prices.length];
                    shows.add(new Show("S" + counter, m.getId(), screen, date, time,
                            price, 8, 10)); // 8 rows x 10 cols = 80 seats
                    counter++;
                }
            }
        }
    }

    // ---------------------------------------------------------------
    // Load / persist helpers
    // ---------------------------------------------------------------

    private void loadMovies() throws IOException {
        movies.clear();
        for (String line : Files.readAllLines(moviesFile, StandardCharsets.UTF_8)) {
            if (!line.isBlank()) movies.add(Movie.fromCsvRow(line));
        }
    }

    private void loadShows() throws IOException {
        shows.clear();
        for (String line : Files.readAllLines(showsFile, StandardCharsets.UTF_8)) {
            if (!line.isBlank()) shows.add(Show.fromCsvRow(line));
        }
    }

    private void loadBookings() throws IOException {
        bookings.clear();
        for (String line : Files.readAllLines(bookingsFile, StandardCharsets.UTF_8)) {
            if (!line.isBlank()) bookings.add(Booking.fromCsvRow(line));
        }
    }

    private void persistMovies() {
        writeLines(moviesFile, movies.stream().map(Movie::toCsvRow).collect(Collectors.toList()));
    }

    private void persistShows() {
        writeLines(showsFile, shows.stream().map(Show::toCsvRow).collect(Collectors.toList()));
    }

    private void persistBookings() {
        writeLines(bookingsFile, bookings.stream().map(Booking::toCsvRow).collect(Collectors.toList()));
    }

    private void writeLines(Path file, List<String> lines) {
        try {
            Files.write(file, lines, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("Failed to write " + file, e);
        }
    }

    // ---------------------------------------------------------------
    // Public DAO-style API used by the GUI
    // ---------------------------------------------------------------

    public List<Movie> getMovies() {
        return Collections.unmodifiableList(movies);
    }

    public Optional<Movie> getMovieById(String id) {
        return movies.stream().filter(m -> m.getId().equals(id)).findFirst();
    }

    public List<Show> getShowsForMovie(String movieId) {
        return shows.stream().filter(s -> s.getMovieId().equals(movieId))
                .collect(Collectors.toList());
    }

    public Optional<Show> getShowById(String id) {
        return shows.stream().filter(s -> s.getId().equals(id)).findFirst();
    }

    /** Seat labels already booked (CONFIRMED) for a given show. */
    public Set<String> getBookedSeats(String showId) {
        Set<String> booked = new HashSet<>();
        for (Booking b : bookings) {
            if (b.getShowId().equals(showId) && "CONFIRMED".equals(b.getStatus())) {
                booked.addAll(Arrays.asList(b.getSeatArray()));
            }
        }
        return booked;
    }

    public List<Booking> getAllBookings() {
        return Collections.unmodifiableList(bookings);
    }

    public List<Booking> getBookingsByEmail(String email) {
        return bookings.stream()
                .filter(b -> b.getCustomerEmail().equalsIgnoreCase(email))
                .collect(Collectors.toList());
    }

    /**
     * Atomically checks seat availability and saves a booking.
     * Returns the created Booking, or throws IllegalStateException if a
     * requested seat was booked by someone else in the meantime.
     */
    public synchronized Booking bookSeats(String showId, String customerName, String email,
                                           String phone, List<String> seatIds, double totalPrice) {
        Set<String> alreadyBooked = getBookedSeats(showId);
        for (String seat : seatIds) {
            if (alreadyBooked.contains(seat)) {
                throw new IllegalStateException("Seat " + seat + " was just booked by someone else. Please choose again.");
            }
        }
        String id = "BKG" + System.currentTimeMillis();
        Booking booking = Booking.createNew(id, showId, customerName, email, phone,
                String.join(",", seatIds), totalPrice);
        bookings.add(booking);
        persistBookings();
        return booking;
    }

    public synchronized boolean cancelBooking(String bookingId) {
        for (Booking b : bookings) {
            if (b.getId().equals(bookingId) && "CONFIRMED".equals(b.getStatus())) {
                b.setStatus("CANCELLED");
                persistBookings();
                return true;
            }
        }
        return false;
    }
}
