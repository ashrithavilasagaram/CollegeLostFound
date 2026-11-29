package com.college.lostfound.servlet;

import com.college.lostfound.config.DB;
import com.college.lostfound.util.Json;
import com.college.lostfound.util.Passwords;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.*;
import java.util.Map;

@WebServlet("/api/login")
public class LoginServlet extends HttpServlet {
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String email=req.getParameter("email"), password=req.getParameter("password");
        try (Connection con=DB.getConnection();
             PreparedStatement ps=con.prepareStatement("SELECT user_id,full_name,password_hash,role FROM users WHERE email=?")) {
            ps.setString(1,email==null?"":email.trim().toLowerCase());
            try (ResultSet rs=ps.executeQuery()) {
                if (rs.next() && Passwords.verify(password==null?"":password,rs.getString("password_hash"))) {
                    HttpSession session=req.getSession(true);
                    session.setAttribute("userId",rs.getInt("user_id"));
                    session.setAttribute("name",rs.getString("full_name"));
                    session.setAttribute("role",rs.getString("role"));
                    Json.send(resp,200,Map.of("message","Login successful","name",rs.getString("full_name"),"role",rs.getString("role")));
                } else Json.send(resp,401,Json.message("Invalid email or password."));
            }
        } catch (Exception e) { getServletContext().log("Login failed",e); Json.send(resp,500,Json.message("Login failed. Check server/database settings.")); }
    }
}
