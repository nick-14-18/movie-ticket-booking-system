package model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Represents a confirmed ticket booking for one show.
 */
public class Booking {
    private static final DateTimeFormatter TS_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final String id;
    private final String showId;
    private final String customerName;
    private final String customerEmail;
    private final String customerPhone;
    private final String seatIds;   // comma-separated seat labels e.g. "A1,A2,A3"
    private final double totalPrice;
    private final String timestamp;
    private String status; // CONFIRMED or CANCELLED

    public Booking(String id, String showId, String customerName, String customerEmail,
                   String customerPhone, String seatIds, double totalPrice,
                   String timestamp, String status) {
        this.id = id;
        this.showId = showId;
        this.customerName = customerName;
        this.customerEmail = customerEmail;
        this.customerPhone = customerPhone;
        this.seatIds = seatIds;
        this.totalPrice = totalPrice;
        this.timestamp = timestamp;
        this.status = status;
    }

    public static Booking createNew(String id, String showId, String customerName,
                                     String customerEmail, String customerPhone,
                                     String seatIds, double totalPrice) {
        return new Booking(id, showId, customerName, customerEmail, customerPhone,
                seatIds, totalPrice, LocalDateTime.now().format(TS_FMT), "CONFIRMED");
    }

    public String getId() { return id; }
    public String getShowId() { return showId; }
    public String getCustomerName() { return customerName; }
    public String getCustomerEmail() { return customerEmail; }
    public String getCustomerPhone() { return customerPhone; }
    public String getSeatIds() { return seatIds; }
    public String[] getSeatArray() { return seatIds.split(","); }
    public double getTotalPrice() { return totalPrice; }
    public String getTimestamp() { return timestamp; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String toCsvRow() {
        return String.join("|", id, showId, customerName, customerEmail, customerPhone,
                seatIds, String.valueOf(totalPrice), timestamp, status);
    }

    public static Booking fromCsvRow(String row) {
        String[] p = row.split("\\|", -1);
        return new Booking(p[0], p[1], p[2], p[3], p[4], p[5],
                Double.parseDouble(p[6]), p[7], p[8]);
    }
}
