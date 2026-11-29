
package com.college.lostfound.servlet;

import com.college.lostfound.config.DB;
import com.college.lostfound.util.Json;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.*;
import java.util.*;

@WebServlet("/api/me")
public class MeServlet extends HttpServlet {

    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        HttpSession s = req.getSession(false);

        if (s == null || s.getAttribute("userId") == null) {
            Json.send(resp, 401, Json.message("Please log in."));
            return;
        }

        int uid = (Integer) s.getAttribute("userId");

        String sql =
            "SELECT user_id, full_name, email, phone, role " +
            "FROM users WHERE user_id = ?";

        try (Connection con = DB.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, uid);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    Map<String, Object> user = new LinkedHashMap<>();

                    user.put("userId", rs.getInt("user_id"));
                    user.put("name", rs.getString("full_name"));
                    user.put("email", rs.getString("email"));
                    user.put("phone", rs.getString("phone"));
                    user.put("role", rs.getString("role"));

                    Json.send(resp, 200, user);

                } else {

                    s.invalidate();

                    Json.send(resp, 401,
                        Json.message("User account not found. Please log in again."));
                }
            }

        } catch (Exception e) {

            getServletContext().log("Profile loading failed", e);

            Json.send(resp, 500,
                Json.message("Could not load profile."));
        }
    }
}
