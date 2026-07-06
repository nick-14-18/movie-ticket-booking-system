package model;

/**
 * Represents a movie available for booking.
 */
public class Movie {
    private final String id;
    private String title;
    private String genre;
    private String language;
    private int durationMinutes;
    private String rating;      // e.g. PG-13, U/A
    private String description;

    public Movie(String id, String title, String genre, String language,
                 int durationMinutes, String rating, String description) {
        this.id = id;
        this.title = title;
        this.genre = genre;
        this.language = language;
        this.durationMinutes = durationMinutes;
        this.rating = rating;
        this.description = description;
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getGenre() { return genre; }
    public String getLanguage() { return language; }
    public int getDurationMinutes() { return durationMinutes; }
    public String getRating() { return rating; }
    public String getDescription() { return description; }

    public String getDurationFormatted() {
        int h = durationMinutes / 60;
        int m = durationMinutes % 60;
        return h + "h " + m + "m";
    }

    /** Serialize to a pipe-delimited CSV row. Fields must not contain '|'. */
    public String toCsvRow() {
        return String.join("|", id, title, genre, language,
                String.valueOf(durationMinutes), rating, description);
    }

    public static Movie fromCsvRow(String row) {
        String[] p = row.split("\\|", -1);
        return new Movie(p[0], p[1], p[2], p[3], Integer.parseInt(p[4]), p[5], p[6]);
    }

    @Override
    public String toString() {
        return title + "  (" + genre + ", " + getDurationFormatted() + ")";
    }
}
