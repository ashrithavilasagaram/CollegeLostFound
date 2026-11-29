package com.college.lostfound.util;
import com.google.gson.Gson;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

public class Json {
    private static final Gson gson = new Gson();
    public static void send(HttpServletResponse response, int status, Object data) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(gson.toJson(data));
    }
    public static Map<String,Object> message(String message) { return Map.of("message", message); }
}
