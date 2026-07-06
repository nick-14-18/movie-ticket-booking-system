package model;

/**
 * Represents a specific showtime (screening) of a movie.
 */
public class Show {
    private final String id;
    private final String movieId;
    private String screenName;
    private String date;   // yyyy-MM-dd
    private String time;   // HH:mm
    private double price;
    private int rows;
    private int cols;

    public Show(String id, String movieId, String screenName, String date,
                String time, double price, int rows, int cols) {
        this.id = id;
        this.movieId = movieId;
        this.screenName = screenName;
        this.date = date;
        this.time = time;
        this.price = price;
        this.rows = rows;
        this.cols = cols;
    }

    public String getId() { return id; }
    public String getMovieId() { return movieId; }
    public String getScreenName() { return screenName; }
    public String getDate() { return date; }
    public String getTime() { return time; }
    public double getPrice() { return price; }
    public int getRows() { return rows; }
    public int getCols() { return cols; }
    public int getTotalSeats() { return rows * cols; }

    public String toCsvRow() {
        return String.join("|", id, movieId, screenName, date, time,
                String.valueOf(price), String.valueOf(rows), String.valueOf(cols));
    }

    public static Show fromCsvRow(String row) {
        String[] p = row.split("\\|", -1);
        return new Show(p[0], p[1], p[2], p[3], p[4],
                Double.parseDouble(p[5]), Integer.parseInt(p[6]), Integer.parseInt(p[7]));
    }

    @Override
    public String toString() {
        return date + "  " + time + "   |   " + screenName + "   |   $" + String.format("%.2f", price);
    }
}
