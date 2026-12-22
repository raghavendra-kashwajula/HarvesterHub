package com.harvesterhub.security;

import com.harvesterhub.entity.enums.RoleName;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import java.io.IOException;

/**
 * Redirects authenticated users to an authorized dashboard only.
 * Any pre-login role selection ("intent") is purely a UX preference and never grants authority.
 */
@Component
public class RoleBasedAuthSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    public static final String SESSION_ACTIVE_ROLE = "ACTIVE_EXPERIENCE_ROLE";

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        if (!(authentication.getPrincipal() instanceof CustomUserDetails principal)) {
            super.onAuthenticationSuccess(request, response, authentication);
            return;
        }

        HttpSession session = request.getSession(true);
        String intent = request.getParameter("intent");
        if (intent != null && !intent.isBlank()) {
            try {
                RoleName requested = RoleName.valueOf(intent.trim().toUpperCase());
                if (principal.hasRole(requested)) {
                    session.setAttribute(SESSION_ACTIVE_ROLE, requested.name());
                    getRedirectStrategy().sendRedirect(request, response, dashboardFor(requested));
                    return;
                }
            } catch (IllegalArgumentException ignored) {
                // Invalid intent ignored safely
            }
        }

        // Fall back to user's actual granted role priority
        RoleName resolved = resolveDefaultRole(principal);
        session.setAttribute(SESSION_ACTIVE_ROLE, resolved.name());

        String targetUrl = dashboardFor(resolved);
        // Preserve invitation link redirects if safe local path
        String next = request.getParameter("next");
        if (next != null && next.startsWith("/") && !next.startsWith("//")) {
            targetUrl = next;
        }
        getRedirectStrategy().sendRedirect(request, response, targetUrl);
    }

    public static RoleName resolveDefaultRole(CustomUserDetails principal) {
        if (principal.hasRole(RoleName.ADMIN)) return RoleName.ADMIN;
        if (principal.hasRole(RoleName.OWNER)) return RoleName.OWNER;
        if (principal.hasRole(RoleName.PARTNER)) return RoleName.PARTNER;
        return RoleName.DRIVER;
    }

    public static String dashboardFor(RoleName role) {
        return switch (role) {
            case ADMIN -> "/admin/dashboard";
            case OWNER -> "/owner/dashboard";
            case PARTNER -> "/partner/dashboard";
            case DRIVER -> "/driver/dashboard";
        };
    }
}
