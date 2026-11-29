
package com.college.lostfound.servlet;

import com.college.lostfound.config.DB;
import com.college.lostfound.service.MatchingService;
import com.college.lostfound.util.Json;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@WebServlet("/api/items")
public class ItemServlet extends HttpServlet {

    // GET: Display active approved LOST and FOUND reports
    @Override
    protected void doGet(HttpServletRequest req,
                         HttpServletResponse resp) throws IOException {

        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        String type = req.getParameter("type");
        String search = req.getParameter("search");

        StringBuilder sql = new StringBuilder(
            "SELECT item_id, user_id, report_type, item_name, " +
            "category, description, location, item_date, image_path, " +
            "status, approval_status, related_lost_item_id " +
            "FROM items " +
            "WHERE approval_status='APPROVED' " +
            "AND status IN ('OPEN','MATCHED') "
        );

        if (type != null && !type.isBlank()) {
            sql.append("AND report_type=? ");
        }

        if (search != null && !search.isBlank()) {
            sql.append(
                "AND (item_name LIKE ? OR category LIKE ? " +
                "OR location LIKE ?) "
            );
        }

        sql.append("ORDER BY created_at DESC");

        try (Connection con = DB.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            int index = 1;

            if (type != null && !type.isBlank()) {
                ps.setString(index++, type.trim().toUpperCase());
            }

            if (search != null && !search.isBlank()) {
                String keyword = "%" + search.trim() + "%";

                ps.setString(index++, keyword);
                ps.setString(index++, keyword);
                ps.setString(index++, keyword);
            }

            List<Map<String, Object>> items = new ArrayList<>();

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    Map<String, Object> item = new HashMap<>();

                    item.put("item_id", rs.getInt("item_id"));
                    item.put("user_id", rs.getInt("user_id"));
                    item.put("report_type", rs.getString("report_type"));
                    item.put("item_name", rs.getString("item_name"));
                    item.put("category", rs.getString("category"));
                    item.put("description", rs.getString("description"));
                    item.put("location", rs.getString("location"));

                    Date date = rs.getDate("item_date");

                    item.put("item_date",
                        date == null ? null : date.toString());

                    item.put("image_path", rs.getString("image_path"));
                    item.put("status", rs.getString("status"));
                    item.put("approval_status",
                        rs.getString("approval_status"));

                    int relatedId =
                        rs.getInt("related_lost_item_id");

                    item.put("related_lost_item_id",
                        rs.wasNull() ? null : relatedId);

                    items.add(item);
                }
            }

            Json.send(resp, 200, items);

        } catch (Exception e) {

            getServletContext().log("Loading items failed", e);

            Json.send(resp, 500,
                Json.message("Unable to load items."));
        }
    }

    // POST: Save LOST or FOUND report
    @Override
    protected void doPost(HttpServletRequest req,
                          HttpServletResponse resp) throws IOException {

        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        HttpSession session = req.getSession(false);

        if (session == null ||
            session.getAttribute("userId") == null) {

            Json.send(resp, 401,
                Json.message("Please login first."));
            return;
        }

        int userId = (Integer) session.getAttribute("userId");

        String reportType = req.getParameter("reportType");
        String itemName = req.getParameter("itemName");
        String category = req.getParameter("category");
        String description = req.getParameter("description");
        String location = req.getParameter("location");
        String itemDateValue = req.getParameter("itemDate");
        String imagePath = req.getParameter("imagePath");

        String relatedLostIdValue =
            req.getParameter("relatedLostItemId");

        // Validate required fields
        if (reportType == null || itemName == null ||
            category == null || location == null ||
            itemDateValue == null ||
            itemName.isBlank() || category.isBlank() ||
            location.isBlank() || itemDateValue.isBlank()) {

            Json.send(resp, 400,
                Json.message("Please fill all required fields."));
            return;
        }

        reportType = reportType.trim().toUpperCase();

        if (!reportType.equals("LOST") &&
            !reportType.equals("FOUND")) {

            Json.send(resp, 400,
                Json.message("Invalid report type."));
            return;
        }

        if (description == null) {
            description = "";
        }

        if (imagePath != null && imagePath.isBlank()) {
            imagePath = null;
        }

        // Validate item date
        Date itemDate;

        try {
            LocalDate selectedDate =
                LocalDate.parse(itemDateValue);

            if (selectedDate.isAfter(LocalDate.now())) {
                Json.send(resp, 400,
                    Json.message("Item date cannot be in the future."));
                return;
            }

            itemDate = Date.valueOf(selectedDate);

        } catch (Exception e) {

            Json.send(resp, 400,
                Json.message("Invalid item date."));
            return;
        }

        Integer relatedLostItemId = null;

        try (Connection con = DB.getConnection()) {

            // FOUND report must be linked to an active approved LOST report
            if (reportType.equals("FOUND")) {

                if (relatedLostIdValue == null ||
                    relatedLostIdValue.isBlank()) {

                    Json.send(resp, 400,
                        Json.message("Please select a LOST report."));
                    return;
                }

                try {
                    relatedLostItemId =
                        Integer.parseInt(relatedLostIdValue);

                    if (relatedLostItemId <= 0) {
                        throw new NumberFormatException();
                    }

                } catch (NumberFormatException e) {

                    Json.send(resp, 400,
                        Json.message("Invalid LOST report selected."));
                    return;
                }

                String lostSql =
                    "SELECT item_date FROM items " +
                    "WHERE item_id=? " +
                    "AND report_type='LOST' " +
                    "AND approval_status='APPROVED' " +
                    "AND status IN ('OPEN','MATCHED')";

                try (PreparedStatement ps =
                         con.prepareStatement(lostSql)) {

                    ps.setInt(1, relatedLostItemId);

                    try (ResultSet rs = ps.executeQuery()) {

                        if (!rs.next()) {

                            Json.send(resp, 400,
                                Json.message(
                                    "Selected LOST report is not available."
                                ));
                            return;
                        }

                        Date lostDate = rs.getDate("item_date");

                        if (lostDate == null) {

                            Json.send(resp, 400,
                                Json.message(
                                    "Selected LOST report has no valid date."
                                ));
                            return;
                        }

                        if (itemDate.before(lostDate)) {

                            Json.send(resp, 400,
                                Json.message(
                                    "Found date cannot be earlier than lost date."
                                ));
                            return;
                        }
                    }
                }
            }

            // LOST reports are approved automatically.
            // FOUND reports require admin approval.
            String approvalStatus =
                reportType.equals("LOST")
                    ? "APPROVED"
                    : "PENDING";

            String insertSql =
                "INSERT INTO items " +
                "(user_id, report_type, item_name, category, " +
                "description, location, item_date, image_path, " +
                "status, approval_status, related_lost_item_id) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'OPEN', ?, ?)";

            int newItemId;

            try (PreparedStatement ps = con.prepareStatement(
                    insertSql, Statement.RETURN_GENERATED_KEYS)) {

                ps.setInt(1, userId);
                ps.setString(2, reportType);
                ps.setString(3, itemName.trim());
                ps.setString(4, category.trim());
                ps.setString(5, description.trim());
                ps.setString(6, location.trim());
                ps.setDate(7, itemDate);

                if (imagePath == null) {
                    ps.setNull(8, java.sql.Types.VARCHAR);
                } else {
                    ps.setString(8, imagePath.trim());
                }

                ps.setString(9, approvalStatus);

                if (relatedLostItemId == null) {
                    ps.setNull(10, java.sql.Types.INTEGER);
                } else {
                    ps.setInt(10, relatedLostItemId);
                }

                int rows = ps.executeUpdate();

                if (rows == 0) {
                    Json.send(resp, 500,
                        Json.message("Item report could not be saved."));
                    return;
                }

                try (ResultSet keys = ps.getGeneratedKeys()) {

                    if (!keys.next()) {
                        Json.send(resp, 500,
                            Json.message("Could not get item ID."));
                        return;
                    }

                    newItemId = keys.getInt(1);
                }
            }

            // Find matches immediately for LOST reports.
            // FOUND reports are matched after admin approval.
            if (reportType.equals("LOST")) {
                MatchingService.findMatches(newItemId);
            }

            String message = reportType.equals("LOST")
                ? "LOST report submitted successfully."
                : "FOUND report submitted for admin approval.";

            Json.send(resp, 201, Json.message(message));

        } catch (Exception e) {

            getServletContext().log("Saving item failed", e);

            Json.send(resp, 500,
                Json.message("Unable to save item."));
        }
    }
}
