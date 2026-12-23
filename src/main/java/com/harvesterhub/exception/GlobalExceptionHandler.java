package com.harvesterhub.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.transaction.TransactionSystemException;

import java.util.UUID;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private String diagnosticId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
    }

    private void addStatus(Model model, HttpStatus status) {
        model.addAttribute("status", status.value());
    }

    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String handleAccessDenied(AccessDeniedException ex, Model model) {
        model.addAttribute("errorTitle", "Access denied");
        model.addAttribute("errorMessage", "You do not have permission to perform this action.");
        return "error/403";
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleNotFound(ResourceNotFoundException ex, Model model) {
        model.addAttribute("errorTitle", "Not found");
        model.addAttribute("errorMessage", ex.getMessage());
        return "error/404";
    }

    @ExceptionHandler(NoResourceFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleMissingStaticResource(NoResourceFoundException ex, Model model) {
        // Browsers request /favicon.ico automatically. A missing static file is a 404, not an app failure.
        addStatus(model, HttpStatus.NOT_FOUND);
        model.addAttribute("errorTitle", "Resource not found");
        model.addAttribute("errorMessage", "The requested page or resource was not found.");
        return "error";
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String handleConflict(OptimisticLockingFailureException ex,
                                 HttpServletRequest request, Model model) {
        String ref = diagnosticId();
        log.warn("[HH-{}] Concurrent update on {} {}", ref, request.getMethod(), request.getRequestURI(), ex);
        addStatus(model, HttpStatus.CONFLICT);
        model.addAttribute("errorTitle", "Record changed");
        model.addAttribute("errorMessage", "This record changed while you were editing it. Reload the page and try again.");
        model.addAttribute("diagnosticId", ref);
        return "error";
    }

    @ExceptionHandler({MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String handleInvalidFormInput(Exception ex, Model model) {
        addStatus(model, HttpStatus.BAD_REQUEST);
        model.addAttribute("errorTitle", "Check the submitted values");
        model.addAttribute("errorMessage", "A required value is missing or has an invalid format. Check dates, amounts, and selected options, then try again.");
        return "error";
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String handleDataIntegrity(DataIntegrityViolationException ex,
                                      HttpServletRequest request, Model model) {
        String ref = diagnosticId();
        log.warn("[HH-{}] Database constraint rejected {} {}", ref,
                request.getMethod(), request.getRequestURI(), ex);
        addStatus(model, HttpStatus.CONFLICT);
        model.addAttribute("errorTitle", "The record could not be saved");
        model.addAttribute("errorMessage", "The database rejected this change. Check for duplicate values and make sure the selected related records still exist.");
        model.addAttribute("diagnosticId", ref);
        return "error";
    }

    @ExceptionHandler(TransactionSystemException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String handleTransactionFailure(TransactionSystemException ex,
                                           HttpServletRequest request, Model model) {
        String ref = diagnosticId();
        log.error("[HH-{}] Transaction failed while processing {} {}", ref,
                request.getMethod(), request.getRequestURI(), ex);
        addStatus(model, HttpStatus.INTERNAL_SERVER_ERROR);
        model.addAttribute("errorTitle", "The change could not be committed");
        model.addAttribute("errorMessage", "The database transaction did not complete. Check the server log using the reference ID below before trying the operation again.");
        model.addAttribute("diagnosticId", ref);
        return "error";
    }

    @ExceptionHandler(DataAccessException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String handleDataAccess(DataAccessException ex,
                                   HttpServletRequest request, Model model) {
        String ref = diagnosticId();
        log.error("[HH-{}] Database operation failed on {} {}", ref,
                request.getMethod(), request.getRequestURI(), ex);
        addStatus(model, HttpStatus.INTERNAL_SERVER_ERROR);
        model.addAttribute("errorTitle", "Database operation failed");
        model.addAttribute("errorMessage", "HarvesterHUb could not complete the database operation. Check the server log using the reference ID below.");
        model.addAttribute("diagnosticId", ref);
        return "error";
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String handleGeneric(Exception ex, HttpServletRequest request, Model model) {
        String ref = diagnosticId();
        log.error("[HH-{}] Unhandled error on {} {}", ref,
                request.getMethod(), request.getRequestURI(), ex);
        addStatus(model, HttpStatus.INTERNAL_SERVER_ERROR);
        model.addAttribute("errorTitle", "Unexpected error");
        model.addAttribute("errorMessage", "The request could not be completed. The technical details are recorded in the server log.");
        model.addAttribute("diagnosticId", ref);
        return "error";
    }
}
