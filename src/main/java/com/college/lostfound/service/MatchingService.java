
package com.college.lostfound.service;

import com.college.lostfound.config.DB;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Date;

import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class MatchingService {

    public static void findMatches(int itemId) throws Exception {

        try (Connection con = DB.getConnection()) {

            con.setAutoCommit(false);

            try {
                String type;
                String name;
                String category;
                String description;
                String location;
                String status;
                String approval;

                Date date;
                Integer relatedLostItemId;

                // Get the report
                String itemSql =
                        "SELECT item_id, report_type, item_name, category, " +
                        "description, location, item_date, approval_status, " +
                        "status, related_lost_item_id " +
                        "FROM items WHERE item_id=? FOR UPDATE";

                try (PreparedStatement ps =
                             con.prepareStatement(itemSql)) {

                    ps.setInt(1, itemId);

                    try (ResultSet rs = ps.executeQuery()) {

                        if (!rs.next()) {
                            con.rollback();
                            return;
                        }

                        type = rs.getString("report_type");
                        name = rs.getString("item_name");
                        category = rs.getString("category");
                        description = rs.getString("description");
                        location = rs.getString("location");
                        date = rs.getDate("item_date");
                        status = rs.getString("status");
                        approval = rs.getString("approval_status");

                        int relatedId =
                                rs.getInt("related_lost_item_id");

                        relatedLostItemId =
                                rs.wasNull() ? null : relatedId;
                    }
                }

                // Only approved and active reports can be matched.
                if (!"APPROVED".equals(approval)
                        || "RETURNED".equals(status)
                        || "REJECTED".equals(status)) {

                    con.commit();
                    return;
                }

                if (!"LOST".equals(type)
                        && !"FOUND".equals(type)) {

                    con.commit();
                    return;
                }

                if ("FOUND".equals(type)
                        && relatedLostItemId == null) {

                    con.commit();
                    return;
                }

                String otherType =
                        "LOST".equals(type) ? "FOUND" : "LOST";

                String sql =
                        "SELECT item_id, item_name, category, description, " +
                        "location, item_date " +
                        "FROM items " +
                        "WHERE report_type=? " +
                        "AND status IN ('OPEN','MATCHED') " +
                        "AND approval_status='APPROVED' " +
                        "AND item_id<>?";

                // A found report must match only its selected lost report.
                if ("FOUND".equals(type)) {
                    sql += " AND item_id=?";
                }

                // A lost report checks only found reports linked to it.
                if ("LOST".equals(type)) {
                    sql += " AND related_lost_item_id=?";
                }

                try (PreparedStatement ps =
                             con.prepareStatement(sql)) {

                    ps.setString(1, otherType);
                    ps.setInt(2, itemId);

                    if ("FOUND".equals(type)) {
                        ps.setInt(3, relatedLostItemId);
                    } else {
                        ps.setInt(3, itemId);
                    }

                    try (ResultSet rs = ps.executeQuery()) {

                        while (rs.next()) {

                            Date otherDate =
                                    rs.getDate("item_date");

                            Date lostDate =
                                    "LOST".equals(type)
                                            ? date : otherDate;

                            Date foundDate =
                                    "FOUND".equals(type)
                                            ? date : otherDate;

                            // Found date must be same as or later
                            // than the lost date.
                            if (foundDate.before(lostDate)) {
                                continue;
                            }

                            double score = 0;

                            String otherName =
                                    rs.getString("item_name");

                            String otherCategory =
                                    rs.getString("category");

                            String otherDescription =
                                    rs.getString("description");

                            String otherLocation =
                                    rs.getString("location");

                            if (same(category, otherCategory)) {
                                score += 30;
                            }

                            if (same(name, otherName)) {
                                score += 30;
                            } else if (partialWordMatch(name, otherName)) {
                                score += 24;
                            }

                            if (similar(location, otherLocation)) {
                                score += 20;
                            }

                            if (description != null
                                    && otherDescription != null
                                    && !description.isBlank()
                                    && !otherDescription.isBlank()
                                    && similar(description, otherDescription)) {

                                score += 10;
                            }

                            long days = Math.abs(
                                    ChronoUnit.DAYS.between(
                                            date.toLocalDate(),
                                            otherDate.toLocalDate()
                                    )
                            );

                            if (days == 0) {
                                score += 10;
                            } else if (days <= 1) {
                                score += 9;
                            } else if (days <= 3) {
                                score += 7;
                            } else if (days <= 7) {
                                score += 4;
                            }

                            // Save matches with score 45 or more.
                            if (score >= 45) {

                                int lostId =
                                        "LOST".equals(type)
                                                ? itemId
                                                : rs.getInt("item_id");

                                int foundId =
                                        "FOUND".equals(type)
                                                ? itemId
                                                : rs.getInt("item_id");

                                String insertSql =
                                        "INSERT IGNORE INTO matches " +
                                        "(lost_item_id, found_item_id, match_score) " +
                                        "VALUES (?, ?, ?)";

                                try (PreparedStatement ins =
                                             con.prepareStatement(insertSql)) {

                                    ins.setInt(1, lostId);
                                    ins.setInt(2, foundId);
                                    ins.setDouble(3, score);

                                    ins.executeUpdate();
                                }
                            }
                        }
                    }
                }

                con.commit();

            } catch (Exception e) {
                con.rollback();
                throw e;
            }
        }
    }

    private static boolean same(String a, String b) {
        return a != null
                && b != null
                && a.trim().equalsIgnoreCase(b.trim());
    }

    private static boolean partialWordMatch(String a, String b) {

        if (a == null || b == null) {
            return false;
        }

        Set<String> wordsA = getWords(a);
        Set<String> wordsB = getWords(b);

        wordsA.retainAll(wordsB);

        return !wordsA.isEmpty();
    }

    private static Set<String> getWords(String text) {

        String cleaned = text.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", " ")
                .trim();

        if (cleaned.isEmpty()) {
            return new HashSet<>();
        }

        return new HashSet<>(Arrays.asList(cleaned.split("\\s+")));
    }

    private static boolean similar(String a, String b) {

        if (a == null || b == null) {
            return false;
        }

        a = a.toLowerCase(Locale.ROOT).trim();
        b = b.toLowerCase(Locale.ROOT).trim();

        return a.equals(b)
                || a.contains(b)
                || b.contains(a);
    }
}
