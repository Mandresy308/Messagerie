package com.messagerie.filter;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebFilter(urlPatterns = {
    "/messagerie.jsp",
    "/profil.jsp",
    "/utilisateurs",
    "/profil",
    "/conversations/*",
    "/messages/*",
    "/mail/*"
})
public class AuthenticationFilter implements Filter {

    @Override
    public void doFilter(
            jakarta.servlet.ServletRequest request,
            jakarta.servlet.ServletResponse response,
            FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        HttpSession session = req.getSession(false);

        if (session == null || session.getAttribute("utilisateurId") == null)
        {
            // Pages HTML : redirection vers la connexion.
            // Appels AJAX (JSON) : un 401, que le JavaScript sait gérer
            // (avant, il recevait la page de login à la place du JSON).
            if (req.getRequestURI().endsWith(".jsp")) {
                resp.sendRedirect(req.getContextPath() + "/login.jsp");
            } else {
                resp.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            }
            return;
        }

        chain.doFilter(request, response);
    }
}
