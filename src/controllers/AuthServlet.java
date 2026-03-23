package controllers;

import com.google.gson.Gson;
import dao.UserDAO;
import model.User;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.*;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import jakarta.servlet.annotation.MultipartConfig;

/**
 * Handles user authentication: register, login, logout, and session check.
 * All endpoints return JSON.
 */

@MultipartConfig
public class AuthServlet extends HttpServlet {

    private final UserDAO userDAO = new UserDAO();
    private final Gson gson = new Gson();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String path = req.getPathInfo(); // /register | /login | /logout
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        if ("/register".equals(path)) {
            handleRegister(req, resp);
        } else if ("/login".equals(path)) {
            handleLogin(req, resp);
        } else if ("/logout".equals(path)) {
            handleLogout(req, resp);
        } else {
            sendError(resp, 404, "Unknown endpoint");
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        // GET /api/auth/me — return session info
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            resp.setStatus(401);
            resp.getWriter().write(gson.toJson(map("error", "Not authenticated")));
            return;
        }

        Map<String, Object> result = new HashMap<>();
        result.put("userId", session.getAttribute("userId"));
        result.put("username", session.getAttribute("username"));
        result.put("role", session.getAttribute("role"));
        resp.getWriter().write(gson.toJson(result));
    }

    // ---------------------------------------------------------
    private void handleRegister(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        String username = req.getParameter("username");
        String email = req.getParameter("email");
        String password = req.getParameter("password");

        if (isBlank(username) || isBlank(email) || isBlank(password)) {
            sendError(resp, 400, "All fields are required");
            return;
        }

        try {
            int userId = userDAO.registerUser(username.trim(), email.trim(), password);
            if (userId == -1) {
                sendError(resp, 409, "Email already registered");
                return;
            }
            resp.setStatus(201);
            resp.getWriter().write(gson.toJson(map("message", "Registration successful", "userId", userId)));
        } catch (SQLException e) {
            sendError(resp, 500, "Database error: " + e.getMessage());
        }
    }

    private void handleLogin(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        String email = req.getParameter("email");
        String password = req.getParameter("password");

        if (isBlank(email) || isBlank(password)) {
            sendError(resp, 400, "Email and password required");
            return;
        }

        try {
            User user = userDAO.loginUser(email.trim(), password);
            if (user == null) {
                sendError(resp, 401, "Invalid email or password");
                return;
            }

            HttpSession session = req.getSession(true);
            session.setAttribute("userId", user.getUserId());
            session.setAttribute("username", user.getUsername());
            session.setAttribute("role", user.getRole());

            Map<String, Object> result = new HashMap<>();
            result.put("message", "Login successful");
            result.put("userId", user.getUserId());
            result.put("username", user.getUsername());
            result.put("role", user.getRole());
            resp.getWriter().write(gson.toJson(result));

        } catch (SQLException e) {
            sendError(resp, 500, "Database error: " + e.getMessage());
        }
    }

    private void handleLogout(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        HttpSession session = req.getSession(false);
        if (session != null)
            session.invalidate();
        resp.getWriter().write(gson.toJson(map("message", "Logged out")));
    }

    // ---------------------------------------------------------
    private void sendError(HttpServletResponse resp, int status, String msg) throws IOException {
        resp.setStatus(status);
        resp.getWriter().write(gson.toJson(map("error", msg)));
    }

    private Map<String, Object> map(Object... kv) {
        Map<String, Object> m = new HashMap<>();
        for (int i = 0; i < kv.length - 1; i += 2)
            m.put(kv[i].toString(), kv[i + 1]);
        return m;
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
