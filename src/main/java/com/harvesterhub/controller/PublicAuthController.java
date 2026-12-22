package com.harvesterhub.controller;

import com.harvesterhub.entity.enums.RoleName;
import com.harvesterhub.exception.BusinessRuleException;
import com.harvesterhub.security.CustomUserDetails;
import com.harvesterhub.security.RoleBasedAuthSuccessHandler;
import com.harvesterhub.service.AccountService;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class PublicAuthController {

    private final AccountService accountService;

    public PublicAuthController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/")
    public String landing() {
        return "landing";
    }

    @GetMapping("/role-select")
    public String roleSelect() {
        return "auth/role-select";
    }

    @GetMapping("/login")
    public String login(@RequestParam(required = false) String intent,
                        @RequestParam(required = false) String next,
                        Model model) {
        String safeIntent = "";
        if (intent != null && (intent.equalsIgnoreCase("owner") || intent.equalsIgnoreCase("partner") || intent.equalsIgnoreCase("driver"))) {
            safeIntent = intent.toUpperCase();
        }
        model.addAttribute("intent", safeIntent);
        model.addAttribute("next", next != null ? next : "");
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerForm(@RequestParam(required = false) String intent, Model model) {
        String safeIntent = "OWNER";
        if (intent != null && (intent.equalsIgnoreCase("partner") || intent.equalsIgnoreCase("driver") || intent.equalsIgnoreCase("owner"))) {
            safeIntent = intent.toUpperCase();
        }
        model.addAttribute("intent", safeIntent);
        return "auth/register";
    }

    @PostMapping("/register")
    public String registerSubmit(@RequestParam String fullName,
                                 @RequestParam String email,
                                 @RequestParam(required = false) String phone,
                                 @RequestParam String password,
                                 @RequestParam String confirmPassword,
                                 @RequestParam(defaultValue = "OWNER") String role,
                                 @RequestParam(required = false) String businessName,
                                 RedirectAttributes ra) {
        if (!password.equals(confirmPassword)) {
            ra.addFlashAttribute("errorMsg", "Passwords do not match.");
            return "redirect:/register?intent=" + role;
        }
        try {
            accountService.register(fullName, email, phone, password, role, businessName);
            ra.addFlashAttribute("successMsg", "Account created. Sign in with your email and password.");
            return "redirect:/login?intent=" + role;
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("errorMsg", ex.getMessage());
            return "redirect:/register?intent=" + role;
        }
    }

    @PostMapping("/switch-role")
    public String switchRole(@RequestParam String targetRole,
                             @AuthenticationPrincipal CustomUserDetails principal,
                             HttpSession session,
                             RedirectAttributes ra) {
        if (principal == null) {
            return "redirect:/login";
        }
        try {
            RoleName requested = RoleName.valueOf(targetRole.trim().toUpperCase());
            if (!principal.hasRole(requested)) {
                ra.addFlashAttribute("errorMsg", "You do not hold the " + requested.name() + " role.");
                return "redirect:" + RoleBasedAuthSuccessHandler.dashboardFor(
                        RoleBasedAuthSuccessHandler.resolveDefaultRole(principal));
            }
            session.setAttribute(RoleBasedAuthSuccessHandler.SESSION_ACTIVE_ROLE, requested.name());
            return "redirect:" + RoleBasedAuthSuccessHandler.dashboardFor(requested);
        } catch (IllegalArgumentException e) {
            return "redirect:/";
        }
    }

    @GetMapping("/error/403")
    public String forbidden() {
        return "error/403";
    }

    @GetMapping("/error/404")
    public String notFound() {
        return "error/404";
    }

    @GetMapping("/error/500")
    public String serverError() {
        return "error/500";
    }
}
