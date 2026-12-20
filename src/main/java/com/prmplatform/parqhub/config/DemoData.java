package com.prmplatform.parqhub.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID;

/** Fills the in-memory database with invented data. Runs only with the "demo" profile. */
@Component
@Profile("demo")
public class DemoData implements CommandLineRunner {

    private static final Object[][] LOTS = {
            {"Colombo", "Pettah", 50, 250}, {"Colombo", "Galle Face", 35, 200}, {"Colombo", "Maligakanda", 24, 140},
            {"Colombo", "Kollupitiya", 30, 180}, {"Galle", "Galle Dutch Fort", 50, 250}, {"Galle", "Galle Beach", 24, 140},
            {"Kandy", "Dalada Maligawa", 50, 250}, {"Kandy", "Lakeside", 30, 180}};
    private static final Object[][] VEHICLES = {
            {1, "CAR-0001", "Car", "Toyota", "Aqua", "White"}, {1, "BIKE-0001", "Bike", "Honda", "Dio", "Blue"},
            {2, "CAR-0002", "Car", "Suzuki", "Alto", "Red"}, {3, "VAN-0001", "Van", "Nissan", "Caravan", "Silver"},
            {4, "CAR-0003", "Car", "Honda", "Vezel", "Black"}};

    private final JdbcTemplate db;
    private final String adminPassword;

    public DemoData(JdbcTemplate db, @Value("${DEMO_ADMIN_PASSWORD:}") String adminPassword) {
        this.db = db;
        // Without a password in the environment nobody can sign in to the admin side.
        this.adminPassword = adminPassword.isBlank() ? UUID.randomUUID().toString() : adminPassword;
    }

    @Override
    public void run(String... args) {
        db.update("INSERT INTO admins (name, email, password, role) VALUES (?, ?, ?, ?)",
                "Example Admin", "admin@example.com", adminPassword, "SUPER_ADMIN");
        String[] users = {"Example Driver", "Example Driver Two", "Example Driver Three", "Example Driver Four"};
        for (int i = 0; i < users.length; i++) {
            db.update("INSERT INTO users (name, email, password, contact_no) VALUES (?, ?, ?, ?)",
                    users[i], i == 0 ? "driver@example.com" : "driver" + (i + 1) + "@example.com",
                    i == 0 ? "demo1234" : UUID.randomUUID().toString(), "0770000000");
        }
        for (Object[] v : VEHICLES) {
            db.update("INSERT INTO vehicles (user_id, vehicle_no, vehicle_type, brand, model, color) VALUES (?, ?, ?, ?, ?, ?)", v);
        }
        String[] status = {"AVAILABLE", "AVAILABLE", "OCCUPIED", "AVAILABLE", "BOOKED"};
        int[] firstSlot = new int[LOTS.length];
        int slot = 1;
        for (int l = 0; l < LOTS.length; l++) {
            db.update("INSERT INTO parking_lots (city, location, total_slots, price_hr) VALUES (?, ?, ?, ?)", LOTS[l]);
            firstSlot[l] = slot;
            for (int s = 0; s < (int) LOTS[l][2]; s++, slot++) {
                db.update("INSERT INTO parking_slots (lot_id, status) VALUES (?, ?)", l + 1, status[(s * 7 + l) % status.length]);
            }
        }
        LocalDateTime now = LocalDateTime.now().withMinute(0).withSecond(0).withNano(0);
        for (int b = 0; b < 24; b++) {
            Object[] vehicle = VEHICLES[b % VEHICLES.length];
            int lot = b % LOTS.length;
            int hours = 1 + b % 4;
            LocalDateTime start = now.minusHours(b * 17L + 5);
            boolean pending = b == 0;
            db.update("INSERT INTO bookings (user_id, vehicle_id, slot_id, start_time, end_time, payment_status) VALUES (?, ?, ?, ?, ?, ?)",
                    vehicle[0], b % VEHICLES.length + 1, firstSlot[lot] + b, start, start.plusHours(hours), pending ? "Pending" : "Completed");
            db.update("INSERT INTO payments (booking_id, amount, method, status, timestamp) VALUES (?, ?, ?, ?, ?)",
                    b + 1, hours * (int) LOTS[lot][3], b % 3 == 0 ? "Cash" : "Card", pending ? "Pending" : "Completed", start);
            db.update("INSERT INTO vehicle_logs (vehicle_id, entry_time, exit_time, lot_id) VALUES (?, ?, ?, ?)",
                    b % VEHICLES.length + 1, start, start.plusHours(hours), lot + 1);
        }
        db.update("INSERT INTO notifications (type, description, timestamp, user_id, admin_id) VALUES ('NONE', ?, ?, 1, 1)",
                "Your booking at Pettah is confirmed.", now.minusHours(5));
        db.update("INSERT INTO notifications (type, description, timestamp, user_id, admin_id) VALUES ('FULL_SLOT', ?, ?, 1, 1)",
                "Galle Face is almost full this evening.", now.minusHours(26));
    }
}
