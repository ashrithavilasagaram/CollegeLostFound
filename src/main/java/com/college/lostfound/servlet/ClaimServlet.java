
package com.college.lostfound.servlet;

import com.college.lostfound.config.DB;
import com.college.lostfound.util.Json;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.*;
import java.util.*;

@WebServlet("/api/claims")
public class ClaimServlet extends HttpServlet {

    // ==========================================
    // GET: VIEW APPROVED CLAIMS AND CONTACT DETAILS
    // ==========================================

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        HttpSession s = req.getSession(false);

        if (s == null || s.getAttribute("userId") == null) {
            Json.send(resp, 401, Json.message("Please log in."));
            return;
        }

        int uid = (Integer) s.getAttribute("userId");

        String sql =
            "SELECT c.claim_id, c.claimant_id, c.claim_status, " +
            "c.recovery_code, " +

            "l.item_name AS lost_name, " +
            "f.item_name AS found_name, " +

            "owner.user_id AS owner_id, " +
            "owner.full_name AS owner_name, " +
            "owner.email AS owner_email, " +
            "owner.phone AS owner_phone, " +

            "finder.user_id AS finder_id, " +
            "finder.full_name AS finder_name, " +
            "finder.email AS finder_email, " +
            "finder.phone AS finder_phone " +

            "FROM claims c " +

            "JOIN matches m ON c.match_id = m.match_id " +

            "JOIN items l ON m.lost_item_id = l.item_id " +
            "JOIN items f ON m.found_item_id = f.item_id " +

            "JOIN users owner ON l.user_id = owner.user_id " +
            "JOIN users finder ON f.user_id = finder.user_id " +

            "WHERE (c.claimant_id = ? OR f.user_id = ?) " +
            "AND c.claim_status IN ('APPROVED', 'RETURNED') " +

            "ORDER BY c.created_at DESC";

        try (
            Connection con = DB.getConnection();
            PreparedStatement ps = con.prepareStatement(sql)
        ) {

            ps.setInt(1, uid);
            ps.setInt(2, uid);

            try (ResultSet rs = ps.executeQuery()) {

                List<Map<String, Object>> rows = new ArrayList<>();

                while (rs.next()) {

                    Map<String, Object> row = new LinkedHashMap<>();

                    int claimantId = rs.getInt("claimant_id");

                    boolean isOwner =
                        rs.getInt("owner_id") == uid;

                    boolean isFinder =
                        rs.getInt("finder_id") == uid;

                    // Basic claim information
                    row.put("claim_id", rs.getInt("claim_id"));

                    row.put(
                        "claim_status",
                        rs.getString("claim_status")
                    );

                    row.put("lost_name", rs.getString("lost_name"));
                    row.put("found_name", rs.getString("found_name"));

                    // Loser details
                    row.put("owner_name", rs.getString("owner_name"));
                    row.put("owner_email", rs.getString("owner_email"));
                    row.put("owner_phone", rs.getString("owner_phone"));

                    // Finder details
                    row.put("finder_name", rs.getString("finder_name"));
                    row.put("finder_email", rs.getString("finder_email"));
                    row.put("finder_phone", rs.getString("finder_phone"));

                    // Identify the logged-in student's role
                    if (isOwner) {

                        row.put("my_role", "LOSER");

                        row.put(
                            "contact_name",
                            rs.getString("finder_name")
                        );

                        row.put(
                            "contact_email",
                            rs.getString("finder_email")
                        );

                        row.put(
                            "contact_phone",
                            rs.getString("finder_phone")
                        );

                    } else if (isFinder) {

                        row.put("my_role", "FINDER");

                        row.put(
                            "contact_name",
                            rs.getString("owner_name")
                        );

                        row.put(
                            "contact_email",
                            rs.getString("owner_email")
                        );

                        row.put(
                            "contact_phone",
                            rs.getString("owner_phone")
                        );
                    }

                    // Only the claimant can see the recovery code
                    row.put(
                        "recovery_code",
                        claimantId == uid
                            ? rs.getString("recovery_code")
                            : null
                    );

                    rows.add(row);
                }

                Json.send(resp, 200, rows);
            }

        } catch (Exception e) {

            getServletContext().log(
                "Approved claims and contact details failed",
                e
            );

            Json.send(
                resp,
                500,
                Json.message("Could not load contact details.")
            );
        }
    }


    // ==========================================
    // POST: SUBMIT A NEW CLAIM
    // ==========================================

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        HttpSession s = req.getSession(false);

        if (s == null || s.getAttribute("userId") == null) {

            Json.send(resp, 401, Json.message("Please log in."));
            return;
        }

        String detail = req.getParameter("ownershipDetail");

        String matchText = req.getParameter("matchId");

        if (matchText == null || matchText.isBlank()) {

            Json.send(
                resp,
                400,
                Json.message("Match ID is required.")
            );

            return;
        }

        if (detail == null || detail.isBlank()) {

            Json.send(
                resp,
                400,
                Json.message(
                    "Describe a private identifying detail to prove ownership."
                )
            );

            return;
        }

        try {

            int matchId = Integer.parseInt(matchText);

            int uid = (Integer) s.getAttribute("userId");

            String sql =
                "INSERT INTO claims " +
                "(match_id, claimant_id, ownership_detail, claim_status) " +

                "SELECT m.match_id, ?, ?, 'PENDING' " +

                "FROM matches m " +

                "JOIN items l ON m.lost_item_id = l.item_id " +
                "JOIN items f ON m.found_item_id = f.item_id " +

                "WHERE m.match_id = ? " +
                "AND l.user_id = ? " +

                "AND m.match_status = 'SUGGESTED' " +

                "AND l.approval_status = 'APPROVED' " +
                "AND f.approval_status = 'APPROVED' " +

                "AND l.status IN ('OPEN', 'MATCHED') " +
                "AND f.status IN ('OPEN', 'MATCHED')";

            try (
                Connection con = DB.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)
            ) {

                ps.setInt(1, uid);
                ps.setString(2, detail.trim());
                ps.setInt(3, matchId);
                ps.setInt(4, uid);

                int result = ps.executeUpdate();

                if (result == 0) {

                    Json.send(
                        resp,
                        403,
                        Json.message(
                            "This match is unavailable or you are not its lost-item owner."
                        )
                    );

                    return;
                }

                Json.send(
                    resp,
                    201,
                    Json.message(
                        "Claim submitted successfully. Wait for admin verification."
                    )
                );
            }

        } catch (NumberFormatException e) {

            Json.send(
                resp,
                400,
                Json.message("Invalid match ID.")
            );

        } catch (SQLIntegrityConstraintViolationException e) {

            Json.send(
                resp,
                409,
                Json.message(
                    "You have already submitted a claim for this match."
                )
            );

        } catch (Exception e) {

            getServletContext().log("Claim submission failed", e);

            Json.send(
                resp,
                500,
                Json.message("Could not submit claim.")
            );
        }
    }
}
