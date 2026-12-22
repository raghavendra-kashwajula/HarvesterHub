package com.harvesterhub.controller;

import com.harvesterhub.security.CustomUserDetails;
import com.harvesterhub.security.RoleBasedAuthSuccessHandler;
import com.harvesterhub.service.NotificationService;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class GlobalModelAttributes {

    private final NotificationService notificationService;

    public GlobalModelAttributes(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @ModelAttribute
    public void populateCommonAttributes(@AuthenticationPrincipal CustomUserDetails principal,
                                         HttpSession session, Model model) {
        if (principal != null) {
            model.addAttribute("currentUserName", principal.getFullName());
            model.addAttribute("currentUserEmail", principal.getEmail());
            model.addAttribute("currentUserRoles", principal.getRoles());
            Object activeRole = session != null
                    ? session.getAttribute(RoleBasedAuthSuccessHandler.SESSION_ACTIVE_ROLE)
                    : null;
            String resolved = activeRole != null
                    ? activeRole.toString()
                    : RoleBasedAuthSuccessHandler.resolveDefaultRole(principal).name();
            model.addAttribute("activeRole", resolved);
            model.addAttribute("unreadNotifications", notificationService.unreadCount(principal.getId()));
        }
    }
}
