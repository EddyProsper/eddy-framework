package mg.eddy.demo.service;

import java.io.IOException;
import java.util.UUID;
import javax.servlet.*;
import javax.servlet.http.*;
import mg.eddy.demo.model.Account;

public class SecurityFilter implements Filter {

    @Override
    public void init(FilterConfig config) throws ServletException {
        try {
            String email = System.getenv("EDDY_ADMIN_EMAIL");
            if (email != null && !email.trim().isEmpty()) {
                AppData.PATIENTS.bootstrapDoctor(
                    email,
                    System.getenv("EDDY_ADMIN_PASSWORD"),
                    System.getenv("EDDY_ADMIN_NAME"),
                    System.getenv("EDDY_ADMIN_SPECIALTY")
                );
            }
            AppData.PATIENTS.ensureDemoAccounts();
        } catch (RuntimeException e) {
            throw new ServletException(e);
        }
    }

    @Override
    public void doFilter(ServletRequest rawRequest, ServletResponse rawResponse, FilterChain chain)
        throws IOException, ServletException
    {
        HttpServletRequest request = (HttpServletRequest) rawRequest;
        HttpServletResponse response = (HttpServletResponse) rawResponse;
        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (path.startsWith("/assets/")) {
            chain.doFilter(request, response);
            return;
        }
        HttpSession session = request.getSession();
        if (!AppData.PATIENTS.hasAccounts()) {
            String remote = request.getRemoteAddr();
            if (
                !(
                    "127.0.0.1".equals(remote) ||
                    "::1".equals(remote) ||
                    "0:0:0:0:0:0:0:1".equals(remote)
                )
            ) {
                response.sendError(403);
                return;
            }
            if (!"/setup".equals(path)) {
                response.sendRedirect(request.getContextPath() + "/setup");
                return;
            }
            chain.doFilter(request, response);
            return;
        }
        if ("/setup".equals(path)) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        if ("/dossier/partage".equals(path) && "GET".equals(request.getMethod())) {
            chain.doFilter(request, response);
            return;
        }
        Account account = (Account) session.getAttribute("account");
        if (account == null && !"/login".equals(path)) {
            if ("/dossier".equals(path) && "GET".equals(request.getMethod())) {
                try {
                    String id = UUID.fromString(request.getParameter("id")).toString();
                    session.setAttribute("requestedDossier", "/dossier?id=" + id);
                } catch (RuntimeException ignored) {
                    session.removeAttribute("requestedDossier");
                }
            }
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        if (
            account != null &&
            !account.isDoctor() &&
            (path.startsWith("/patients") ||
                path.startsWith("/medecin") ||
                path.startsWith("/medicaments") ||
                path.startsWith("/consultations/answer"))
        ) {
            response.sendError(403);
            return;
        }
        if (account != null && account.isDoctor() && path.startsWith("/consultations/new")) {
            response.sendError(403);
            return;
        }
        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {}
}
