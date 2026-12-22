package com.harvesterhub.controller;

import com.harvesterhub.entity.Business;
import com.harvesterhub.entity.User;
import com.harvesterhub.entity.enums.ApplicationStatus;
import com.harvesterhub.entity.enums.JobStatus;
import com.harvesterhub.exception.BusinessRuleException;
import com.harvesterhub.security.AuthorizationService;
import com.harvesterhub.service.AccountService;
import com.harvesterhub.service.RecruitmentService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.LocalDate;

@Controller
@RequestMapping("/recruitment")
public class RecruitmentController {

    private final AuthorizationService authService;
    private final AccountService accountService;
    private final RecruitmentService recruitmentService;

    public RecruitmentController(AuthorizationService authService,
                                 AccountService accountService,
                                 RecruitmentService recruitmentService) {
        this.authService = authService;
        this.accountService = accountService;
        this.recruitmentService = recruitmentService;
    }

    @GetMapping
    public String browse(Model model) {
        model.addAttribute("jobs", recruitmentService.listOpenJobs());
        return "recruitment/browse";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("job", recruitmentService.getJob(id));
        return "recruitment/detail";
    }

    @PostMapping("/{id}/apply")
    public String apply(@PathVariable Long id,
                        @RequestParam String fullName,
                        @RequestParam String phone,
                        @RequestParam(required = false) Integer experienceYears,
                        @RequestParam(required = false) String licenseNumber,
                        @RequestParam(required = false) String coverNote,
                        RedirectAttributes ra) {
        User user = authService.getCurrentUser();
        try {
            recruitmentService.applyToJob(id, user, fullName, phone, experienceYears, licenseNumber, coverNote);
            ra.addFlashAttribute("successMsg", "Application submitted.");
            return "redirect:/recruitment/my-applications";
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("errorMsg", ex.getMessage());
            return "redirect:/recruitment/" + id;
        }
    }

    @GetMapping("/my-applications")
    public String myApplications(Model model) {
        User user = authService.getCurrentUser();
        model.addAttribute("applications", recruitmentService.listMyApplications(user.getId()));
        return "recruitment/my-applications";
    }

    @PostMapping("/applications/{id}/withdraw")
    public String withdraw(@PathVariable Long id, RedirectAttributes ra) {
        User user = authService.getCurrentUser();
        recruitmentService.withdrawApplication(id, user);
        ra.addFlashAttribute("successMsg", "Application withdrawn.");
        return "redirect:/recruitment/my-applications";
    }

    @GetMapping("/manage")
    public String manage(Model model) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        model.addAttribute("jobs", recruitmentService.listJobsForBusiness(biz.getId()));
        model.addAttribute("jobStatuses", JobStatus.values());
        return "recruitment/manage";
    }

    @PostMapping("/manage/new")
    public String createJob(@RequestParam String title,
                            @RequestParam String location,
                            @RequestParam(required = false) String experienceReq,
                            @RequestParam(required = false) String licenseReq,
                            @RequestParam(required = false) String wageRange,
                            @RequestParam(defaultValue = "SEASONAL") String employmentType,
                            @RequestParam String description,
                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate deadline,
                            RedirectAttributes ra) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        recruitmentService.createJob(biz, user, title, location, experienceReq, licenseReq,
                wageRange, employmentType, description, deadline);
        ra.addFlashAttribute("successMsg", "Job listing published.");
        return "redirect:/recruitment/manage";
    }

    @PostMapping("/manage/{id}/status")
    public String updateJobStatus(@PathVariable Long id, @RequestParam JobStatus status, RedirectAttributes ra) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        recruitmentService.updateJobStatus(id, biz, user, status);
        ra.addFlashAttribute("successMsg", "Listing status updated.");
        return "redirect:/recruitment/manage";
    }

    @GetMapping("/manage/{id}/applications")
    public String manageApplications(@PathVariable Long id, Model model) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        model.addAttribute("job", recruitmentService.getJob(id));
        model.addAttribute("applications", recruitmentService.listApplicationsForJob(id, biz));
        model.addAttribute("appStatuses", ApplicationStatus.values());
        return "recruitment/applications";
    }

    @PostMapping("/manage/applications/{appId}/status")
    public String updateAppStatus(@PathVariable Long appId,
                                  @RequestParam Long jobId,
                                  @RequestParam ApplicationStatus status,
                                  @RequestParam(required = false) String recruiterNotes,
                                  RedirectAttributes ra) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        recruitmentService.updateApplicationStatus(appId, biz, user, status, recruiterNotes);
        ra.addFlashAttribute("successMsg", "Application status updated.");
        return "redirect:/recruitment/manage/" + jobId + "/applications";
    }
}
