package controllers;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.*;
import java.io.*;

/**
 * Auth guard filter — protects booking and seat-locking endpoints.
 * Returns HTTP 401 if no valid session exists.
 */
@WebFilter(urlPatterns = { "/api/bookings/*", "/api/seats/lock" })
public class SessionFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.setContentType("application/json");
            resp.getWriter().write("{\"error\":\"Authentication required. Please login.\"}");
            return;
        }

        chain.doFilter(request, response);
    }
}
