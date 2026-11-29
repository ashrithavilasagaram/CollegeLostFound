
package com.college.lostfound.servlet;

import com.college.lostfound.config.DB;
import com.college.lostfound.service.MatchingService;
import com.college.lostfound.util.Json;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.*;
import java.util.*;

@WebServlet("/api/matches")
public class MatchServlet extends HttpServlet {

    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        HttpSession s = req.getSession(false);

        if (s == null || s.getAttribute("userId") == null) {
            Json.send(resp, 401, Json.message("Please log in."));
            return;
        }

        int uid = (Integer) s.getAttribute("userId");

        String sql =
            "SELECT m.match_id, m.match_score, m.match_status, " +
            "l.item_id lost_id, l.item_name lost_name, l.location lost_location, " +
            "f.item_id found_id, f.item_name found_name, f.location found_location, " +
            "l.user_id lost_owner_id " +
            "FROM matches m " +
            "JOIN items l ON m.lost_item_id = l.item_id " +
            "JOIN items f ON m.found_item_id = f.item_id " +
            "WHERE (l.user_id = ? OR f.user_id = ?) " +
            "AND l.approval_status = 'APPROVED' " +
            "AND f.approval_status = 'APPROVED' " +
            "AND l.status IN ('OPEN','MATCHED') " +
            "AND f.status IN ('OPEN','MATCHED') " +
            "AND m.match_status <> 'REJECTED' " +
            "ORDER BY m.match_score DESC";

        try (Connection con = DB.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, uid);
            ps.setInt(2, uid);

            try (ResultSet rs = ps.executeQuery()) {

                List<Map<String, Object>> list = new ArrayList<>();

                while (rs.next()) {

                    Map<String, Object> m = new LinkedHashMap<>();

                    double score = rs.getDouble("match_score");

                    m.put("match_id", rs.getInt("match_id"));
                    m.put("match_score", score);
                    m.put("match_percentage", Math.round(score));
                    m.put("match_status", rs.getString("match_status"));

                    m.put("lost_id", rs.getInt("lost_id"));
                    m.put("lost_name", rs.getString("lost_name"));
                    m.put("lost_location", rs.getString("lost_location"));

                    m.put("found_id", rs.getInt("found_id"));
                    m.put("found_name", rs.getString("found_name"));
                    m.put("found_location", rs.getString("found_location"));

                    boolean canClaim =
                        rs.getInt("lost_owner_id") == uid;

                    m.put("canClaim", canClaim);

                    list.add(m);
                }

                Json.send(resp, 200, list);
            }

        } catch (Exception e) {

            getServletContext().log("Matches failed", e);

            Json.send(resp, 500,
                Json.message("Could not load matches."));
        }
    }

    // Manual matching for the user's own report
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        HttpSession s = req.getSession(false);

        if (s == null || s.getAttribute("userId") == null) {
            Json.send(resp, 401, Json.message("Please log in."));
            return;
        }

        try {

            int uid = (Integer) s.getAttribute("userId");

            String idText = req.getParameter("itemId");

            if (idText == null || idText.isBlank()) {
                Json.send(resp, 400, Json.message("Item ID is required."));
                return;
            }

            int id = Integer.parseInt(idText);

            String sql =
                "SELECT user_id, approval_status, status " +
                "FROM items WHERE item_id = ?";

            try (Connection c = DB.getConnection();
                 PreparedStatement p = c.prepareStatement(sql)) {

                p.setInt(1, id);

                try (ResultSet r = p.executeQuery()) {

                    if (!r.next()) {
                        Json.send(resp, 404,
                            Json.message("Report not found."));
                        return;
                    }

                    if (r.getInt("user_id") != uid) {
                        Json.send(resp, 403,
                            Json.message("You can only run matching for your own report."));
                        return;
                    }

                    if (!"APPROVED".equals(r.getString("approval_status")) ||
                        !Arrays.asList("OPEN", "MATCHED")
                            .contains(r.getString("status"))) {

                        Json.send(resp, 400,
                            Json.message("This report is not available for matching."));
                        return;
                    }
                }
            }

            MatchingService.findMatches(id);

            Json.send(resp, 200,
                Json.message("Matching completed successfully."));

        } catch (NumberFormatException e) {

            Json.send(resp, 400,
                Json.message("Invalid item ID."));

        } catch (Exception e) {

            getServletContext().log("Matching failed", e);

            Json.send(resp, 500,
                Json.message("Matching could not be completed."));
        }
    }
}
