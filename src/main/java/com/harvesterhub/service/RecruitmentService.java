package com.harvesterhub.service;

import com.harvesterhub.audit.AuditService;
import com.harvesterhub.entity.Business;
import com.harvesterhub.entity.JobApplication;
import com.harvesterhub.entity.JobListing;
import com.harvesterhub.entity.User;
import com.harvesterhub.entity.enums.ApplicationStatus;
import com.harvesterhub.entity.enums.JobStatus;
import com.harvesterhub.exception.BusinessRuleException;
import com.harvesterhub.exception.ResourceNotFoundException;
import com.harvesterhub.repository.JobApplicationRepository;
import com.harvesterhub.repository.JobListingRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.List;

@Service
public class RecruitmentService {

    private final JobListingRepository jobRepository;
    private final JobApplicationRepository applicationRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public RecruitmentService(JobListingRepository jobRepository,
                              JobApplicationRepository applicationRepository,
                              NotificationService notificationService,
                              AuditService auditService) {
        this.jobRepository = jobRepository;
        this.applicationRepository = applicationRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    public List<JobListing> listOpenJobs() {
        return jobRepository.findByStatusOrderByCreatedAtDesc(JobStatus.OPEN);
    }

    public List<JobListing> listJobsForBusiness(Long businessId) {
        return jobRepository.findByBusinessIdOrderByCreatedAtDesc(businessId);
    }

    public JobListing getJob(Long id) {
        return jobRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Job listing not found."));
    }

    @Transactional
    public JobListing createJob(Business business, User actor, String title, String location,
                                String experienceReq, String licenseReq, String wageRange,
                                String employmentType, String description, LocalDate deadline) {
        JobListing job = new JobListing();
        job.setBusiness(business);
        job.setTitle(title.trim());
        job.setLocation(location.trim());
        job.setExperienceReq(experienceReq);
        job.setLicenseReq(licenseReq);
        job.setWageRange(wageRange);
        job.setEmploymentType(employmentType != null && !employmentType.isBlank() ? employmentType : "SEASONAL");
        job.setDescription(description.trim());
        job.setDeadline(deadline);
        job.setStatus(JobStatus.OPEN);
        job.setCreatedBy(actor);
        JobListing saved = jobRepository.save(job);
        auditService.record(business.getId(), actor, "JOB_POSTED", "JobListing", saved.getId(),
                "Published driver recruitment listing", "title=" + saved.getTitle());
        return saved;
    }

    @Transactional
    public void updateJobStatus(Long jobId, Business business, User actor, JobStatus status) {
        JobListing job = jobRepository.findByIdAndBusinessId(jobId, business.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Job listing not found in your business."));
        job.setStatus(status);
        jobRepository.save(job);
        auditService.record(business.getId(), actor, "JOB_STATUS_CHANGED", "JobListing", job.getId(),
                "Updated status to " + status.name(), "status=" + status.name());
    }

    @Transactional
    public JobApplication applyToJob(Long jobId, User applicant, String fullName, String phone,
                                       Integer experienceYears, String licenseNumber, String coverNote) {
        JobListing job = getJob(jobId);
        if (job.getStatus() != JobStatus.OPEN) {
            throw new BusinessRuleException("This job listing is no longer accepting applications.");
        }
        if (applicationRepository.existsByJobListingIdAndApplicantUserId(jobId, applicant.getId())) {
            throw new BusinessRuleException("You have already applied for this job.");
        }

        JobApplication app = new JobApplication();
        app.setJobListing(job);
        app.setApplicantUser(applicant);
        app.setFullName(fullName.trim());
        app.setPhone(phone.trim());
        app.setExperienceYears(experienceYears);
        app.setLicenseNumber(licenseNumber);
        app.setCoverNote(coverNote);
        app.setStatus(ApplicationStatus.SUBMITTED);
        JobApplication saved = applicationRepository.save(app);

        notificationService.send(job.getBusiness().getOwner(), job.getBusiness().getId(),
                "RECRUITMENT", "New job application: " + job.getTitle(),
                fullName + " applied for " + job.getTitle() + ".",
                "/recruitment/manage/" + job.getId() + "/applications");
        return saved;
    }

    public List<JobApplication> listApplicationsForJob(Long jobId, Business business) {
        JobListing job = jobRepository.findByIdAndBusinessId(jobId, business.getId())
                .orElseThrow(() -> new AccessDeniedException("You cannot view applications for another business's listing."));
        return applicationRepository.findByJobListingIdOrderByCreatedAtDesc(job.getId());
    }

    @Transactional
    public void updateApplicationStatus(Long applicationId, Business business, User actor,
                                        ApplicationStatus status, String recruiterNotes) {
        JobApplication app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found."));
        if (!app.getJobListing().getBusiness().getId().equals(business.getId())) {
            throw new AccessDeniedException("You cannot review applications belonging to another business.");
        }
        app.setStatus(status);
        app.setRecruiterNotes(recruiterNotes);
        applicationRepository.save(app);

        notificationService.send(app.getApplicantUser(), business.getId(),
                "RECRUITMENT", "Application update: " + app.getJobListing().getTitle(),
                "Your application status is now " + status.name().replace('_', ' ') + ".",
                "/recruitment/my-applications");
    }

    public List<JobApplication> listMyApplications(Long userId) {
        return applicationRepository.findByApplicantUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional
    public void withdrawApplication(Long applicationId, User applicant) {
        JobApplication app = applicationRepository.findByIdAndApplicantUserId(applicationId, applicant.getId())
                .orElseThrow(() -> new AccessDeniedException("You can only withdraw your own application."));
        app.setStatus(ApplicationStatus.WITHDRAWN);
        applicationRepository.save(app);
    }
}
