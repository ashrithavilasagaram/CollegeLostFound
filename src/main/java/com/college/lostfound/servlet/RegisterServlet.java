
package com.college.lostfound.servlet;

import com.college.lostfound.config.DB;
import com.college.lostfound.util.Json;
import com.college.lostfound.util.Passwords;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.*;

@WebServlet("/api/register")
public class RegisterServlet extends HttpServlet {

    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        String name = req.getParameter("fullName");
        String email = req.getParameter("email");
        String phone = req.getParameter("phone");
        String password = req.getParameter("password");

        // Validate registration details
        if (name == null || email == null || password == null ||
            name.isBlank() || email.isBlank() || password.length() < 8) {

            Json.send(resp, 400,
                Json.message("Enter all details. Password must have at least 8 characters."));
            return;
        }

        // Every new account is automatically a STUDENT
        String role = "STUDENT";

        String sql = "INSERT INTO users " +
                "(full_name, email, phone, password_hash, role) " +
                "VALUES (?, ?, ?, ?, ?)";

        try (Connection con = DB.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, name.trim());
            ps.setString(2, email.trim().toLowerCase());
            ps.setString(3, phone == null ? null : phone.trim());
            ps.setString(4, Passwords.hash(password));
            ps.setString(5, role);

            ps.executeUpdate();

            Json.send(resp, 201,
                Json.message("Registration successful. Please log in."));

        } catch (SQLIntegrityConstraintViolationException e) {

            Json.send(resp, 409,
                Json.message("This email is already registered."));

        } catch (Exception e) {

            getServletContext().log("Registration failed", e);

            Json.send(resp, 500,
                Json.message("Could not register. Check server/database settings."));
        }
    }
}
