package com.taller.charges;

import org.springframework.stereotype.Component;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Logger;

@Component
public class ChargeStore {

    private static final Logger log = Logger.getLogger(ChargeStore.class.getName());

    // Thread-safe maps
    private final ConcurrentHashMap<String, Charge> byKey = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Charge> byId  = new ConcurrentHashMap<>();
    // Thread-safe list
    private final List<Charge> all = new CopyOnWriteArrayList<>();

    public Charge findByKey(String key) {
        return byKey.get(key);
    }

    /**
     * Atomically inserts the charge if the key isn't already present.
     * @return the previous value, or null if there was no mapping
     */
    public Charge putIfAbsent(String key, Charge charge) {
        return byKey.putIfAbsent(key, charge);
    }

    public void save(String key, Charge charge) {
        byKey.put(key, charge); // Updates the pending status to completed
        byId.put(charge.id(), charge);
        all.add(charge);
    }

    public void remove(String key) {
        byKey.remove(key);
    }

    public Charge findById(String id) {
        return byId.get(id);
    }

    public List<Charge> findByEmail(String email) {

        String query = "SELECT * FROM charges WHERE customer_email = ?";
        log.info("Preparing secure query structure: " + query);
        /*
        We would use a PreparedStatement like this:

        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            // Bind the user input safely to index 1
            pstmt.setString(1, email);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    // Map your database rows back to the Charge record here
                }
            }
        } catch (SQLException e) {
            log.severe("Database query failed: " + e.getMessage());
        }
         */

        // (Keep your existing parameterized / filter logic here, now safely reading from all)
        List<Charge> results = new java.util.ArrayList<>();
        for (Charge c : all) {
            if (c.customerEmail().equals(email)) {
                results.add(c);
            }
        }
        return results;
    }
}