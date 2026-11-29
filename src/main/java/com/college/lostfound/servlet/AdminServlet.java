
package com.college.lostfound.servlet;

import com.college.lostfound.config.DB;
import com.college.lostfound.service.MatchingService;
import com.college.lostfound.util.Json;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.*;
import java.util.*;

@WebServlet(urlPatterns = {
    "/api/admin/claims",
    "/api/admin/found-reports"
})
public class AdminServlet extends HttpServlet {

    // Check admin login
    private boolean admin(HttpServletRequest req) {
        HttpSession s = req.getSession(false);

        return s != null &&
               "ADMIN".equals(s.getAttribute("role"));
    }

    // Read ID safely
    private Integer getId(HttpServletRequest req, String parameter) {
        String value = req.getParameter(parameter);

        if (value == null || value.isBlank() ||
            value.equals("undefined") || value.equals("null")) {
            return null;
        }

        try {
            int id = Integer.parseInt(value);
            return id > 0 ? id : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // Accept status or action from JavaScript
    private String getStatus(HttpServletRequest req) {
        String status = req.getParameter("status");

        if (status == null || status.isBlank()) {
            status = req.getParameter("action");
        }

        return status == null ? "" : status.trim().toUpperCase();
    }

    // GET requests
    @Override
    protected void doGet(HttpServletRequest req,
                         HttpServletResponse resp) throws IOException {

        if (!admin(req)) {
            Json.send(resp, 403, Json.message("Admin access only."));
            return;
        }

        String path = req.getServletPath();

        if (path.endsWith("found-reports")) {
            listFoundReports(resp);
        } else {
            listClaims(resp);
        }
    }

    // Display pending FOUND reports
    private void listFoundReports(HttpServletResponse resp)
            throws IOException {

        String sql =
            "SELECT i.item_id, i.item_name, i.category, " +
            "i.description, i.location, i.item_date, " +
            "i.approval_status, u.full_name, u.email, u.phone " +
            "FROM items i " +
            "JOIN users u ON i.user_id = u.user_id " +
            "WHERE i.report_type = 'FOUND' " +
            "AND i.approval_status = 'PENDING' " +
            "AND i.status <> 'RETURNED' " +
            "ORDER BY i.created_at";

        try (Connection c = DB.getConnection();
             PreparedStatement p = c.prepareStatement(sql);
             ResultSet r = p.executeQuery()) {

            List<Map<String, Object>> rows = new ArrayList<>();

            while (r.next()) {
                Map<String, Object> m = new LinkedHashMap<>();

                for (String k : new String[]{
                    "item_id", "item_name", "category",
                    "description", "location", "item_date",
                    "approval_status", "full_name", "email", "phone"
                }) {
                    Object value = r.getObject(k);

                    if (value instanceof java.sql.Date) {
                        value = value.toString();
                    }

                    m.put(k, value);
                }

                rows.add(m);
            }

            Json.send(resp, 200, rows);

        } catch (Exception e) {
            getServletContext().log("Admin found reports failed", e);

            Json.send(resp, 500,
                Json.message("Could not load found reports."));
        }
    }

    // Display active claims only
    // RETURNED claims are hidden from this report
    private void listClaims(HttpServletResponse resp)
            throws IOException {

        String sql =
            "SELECT c.claim_id, c.ownership_detail, " +
            "c.claim_status, c.created_at, " +
            "u.full_name AS claimant, " +
            "l.item_name AS lost_name, " +
            "f.item_name AS found_name, " +
            "fu.full_name AS finder_name, " +
            "owner.email AS owner_email, " +
            "owner.phone AS owner_phone, " +
            "fu.email AS finder_email, " +
            "fu.phone AS finder_phone " +
            "FROM claims c " +
            "JOIN users u ON c.claimant_id = u.user_id " +
            "JOIN matches m ON c.match_id = m.match_id " +
            "JOIN items l ON m.lost_item_id = l.item_id " +
            "JOIN items f ON m.found_item_id = f.item_id " +
            "JOIN users fu ON f.user_id = fu.user_id " +
            "JOIN users owner ON l.user_id = owner.user_id " +
            "WHERE c.claim_status <> 'RETURNED' " +
            "ORDER BY c.created_at DESC";

        try (Connection c = DB.getConnection();
             PreparedStatement p = c.prepareStatement(sql);
             ResultSet r = p.executeQuery()) {

            List<Map<String, Object>> rows = new ArrayList<>();

            while (r.next()) {
                Map<String, Object> m = new LinkedHashMap<>();

                for (String k : new String[]{
                    "claim_id", "ownership_detail", "claim_status",
                    "claimant", "lost_name", "found_name",
                    "finder_name", "owner_email", "owner_phone",
                    "finder_email", "finder_phone"
                }) {
                    m.put(k, r.getObject(k));
                }

                rows.add(m);
            }

            Json.send(resp, 200, rows);

        } catch (Exception e) {
            getServletContext().log("Admin claims failed", e);

            Json.send(resp, 500,
                Json.message("Could not load claims."));
        }
    }

    // POST requests
    @Override
    protected void doPost(HttpServletRequest req,
                          HttpServletResponse resp) throws IOException {

        if (!admin(req)) {
            Json.send(resp, 403, Json.message("Admin access only."));
            return;
        }

        String path = req.getServletPath();

        try {
            if (path.endsWith("found-reports")) {
                reviewFound(req, resp);
            } else {
                reviewClaim(req, resp);
            }
        } catch (Exception e) {
            getServletContext().log("Admin update failed", e);

            Json.send(resp, 500,
                Json.message("Could not update the request."));
        }
    }

    // Approve or reject FOUND report
    private void reviewFound(HttpServletRequest req,
                             HttpServletResponse resp) throws Exception {

        Integer id = getId(req, "itemId");
        String status = getStatus(req);

        if (id == null) {
            Json.send(resp, 400, Json.message("Invalid item ID."));
            return;
        }

        if (!status.equals("APPROVED") &&
            !status.equals("REJECTED")) {

            Json.send(resp, 400,
                Json.message("Invalid report status."));
            return;
        }

        int adminId = (Integer)
            req.getSession(false).getAttribute("userId");

        String sql =
            "UPDATE items SET approval_status=?, " +
            "reviewed_by=?, reviewed_at=NOW(), status=? " +
            "WHERE item_id=? AND report_type='FOUND' " +
            "AND approval_status='PENDING'";

        try (Connection c = DB.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {

            p.setString(1, status);
            p.setInt(2, adminId);

            p.setString(3,
                status.equals("REJECTED") ? "REJECTED" : "OPEN");

            p.setInt(4, id);

            int n = p.executeUpdate();

            if (n == 0) {
                Json.send(resp, 404,
                    Json.message("Pending found report not found."));
                return;
            }
        }

        // Find matches after approval
        if (status.equals("APPROVED")) {
            MatchingService.findMatches(id);
        }

        Json.send(resp, 200,
            Json.message("Found-item report " +
                status.toLowerCase() + "."));
    }

    // Approve, reject or mark claim returned
    private void reviewClaim(HttpServletRequest req,
                             HttpServletResponse resp) throws Exception {

        Integer id = getId(req, "claimId");
        String status = getStatus(req);

        if (id == null) {
            Json.send(resp, 400, Json.message("Invalid claim ID."));
            return;
        }

        if (!status.equals("APPROVED") &&
            !status.equals("REJECTED") &&
            !status.equals("RETURNED")) {

            Json.send(resp, 400,
                Json.message("Invalid claim status."));
            return;
        }

        int adminId = (Integer)
            req.getSession(false).getAttribute("userId");

        try (Connection c = DB.getConnection()) {

            c.setAutoCommit(false);

            try {

                // MARK CLAIM AS RETURNED
                if (status.equals("RETURNED")) {

                    String claimSql =
                        "UPDATE claims SET claim_status='RETURNED', " +
                        "returned_at=NOW(), reviewed_by=?, reviewed_at=NOW() " +
                        "WHERE claim_id=? AND claim_status='APPROVED'";

                    try (PreparedStatement p =
                             c.prepareStatement(claimSql)) {

                        p.setInt(1, adminId);
                        p.setInt(2, id);

                        if (p.executeUpdate() == 0) {
                            c.rollback();

                            Json.send(resp, 400,
                                Json.message(
                                    "Only an approved claim can be marked returned."
                                ));
                            return;
                        }
                    }

                    // Mark both LOST and FOUND items as RETURNED
                    String itemSql =
                        "UPDATE items i " +
                        "JOIN matches m ON " +
                        "(i.item_id = m.lost_item_id " +
                        "OR i.item_id = m.found_item_id) " +
                        "JOIN claims cl ON cl.match_id = m.match_id " +
                        "SET i.status = 'RETURNED' " +
                        "WHERE cl.claim_id = ?";

                    try (PreparedStatement p =
                             c.prepareStatement(itemSql)) {

                        p.setInt(1, id);
                        p.executeUpdate();
                    }

                    c.commit();

                    Json.send(resp, 200,
                        Json.message("Item marked as returned successfully."));

                    return;
                }

                // APPROVE OR REJECT PENDING CLAIM
                String code = status.equals("APPROVED")
                    ? String.format("%06d",
                        new java.security.SecureRandom()
                            .nextInt(1000000))
                    : null;

                String sql =
                    "UPDATE claims SET claim_status=?, " +
                    "recovery_code=?, reviewed_by=?, " +
                    "reviewed_at=NOW() " +
                    "WHERE claim_id=? AND claim_status='PENDING'";

                try (PreparedStatement p =
                         c.prepareStatement(sql)) {

                    p.setString(1, status);
                    p.setString(2, code);
                    p.setInt(3, adminId);
                    p.setInt(4, id);

                    if (p.executeUpdate() == 0) {
                        c.rollback();

                        Json.send(resp, 404,
                            Json.message("Pending claim not found."));
                        return;
                    }
                }

                // Lock both items while approved claim is completed
                if (status.equals("APPROVED")) {

                    String itemSql =
                        "UPDATE items i " +
                        "JOIN matches m ON " +
                        "(i.item_id = m.lost_item_id " +
                        "OR i.item_id = m.found_item_id) " +
                        "JOIN claims cl ON cl.match_id = m.match_id " +
                        "SET i.status = 'CLAIM_PENDING' " +
                        "WHERE cl.claim_id = ?";

                    try (PreparedStatement p =
                             c.prepareStatement(itemSql)) {

                        p.setInt(1, id);
                        p.executeUpdate();
                    }
                }

                c.commit();

            } catch (Exception e) {
                c.rollback();
                throw e;
            }
        }

        Json.send(resp, 200,
            Json.message("Claim " + status.toLowerCase() +
                ". Contact details are now available to the claimant and finder."));
    }
}
