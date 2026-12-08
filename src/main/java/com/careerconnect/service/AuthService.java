package com.careerconnect.service;

import com.careerconnect.dto.AuthUserResponse;
import com.careerconnect.dto.LoginRequest;
import com.careerconnect.dto.RegisterRequest;
import com.careerconnect.exception.BadRequestException;
import com.careerconnect.exception.DuplicateResourceException;
import com.careerconnect.exception.ForbiddenException;
import com.careerconnect.exception.ResourceNotFoundException;
import com.careerconnect.model.*;
import com.careerconnect.repository.RecruiterProfileRepository;
import com.careerconnect.repository.StudentProfileRepository;
import com.careerconnect.repository.UserRepository;
import com.careerconnect.security.CustomUserDetails;
import com.careerconnect.util.DtoMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final ProfileService profileService;
    private final NotificationService notificationService;
    private final EmailService emailService;

    public AuthService(UserRepository userRepository,
                       StudentProfileRepository studentProfileRepository,
                       RecruiterProfileRepository recruiterProfileRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       SecurityContextRepository securityContextRepository,
                       ProfileService profileService,
                       NotificationService notificationService,
                       EmailService emailService) {
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.recruiterProfileRepository = recruiterProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.profileService = profileService;
        this.notificationService = notificationService;
        this.emailService = emailService;
    }

    @Transactional
    public AuthUserResponse register(RegisterRequest req) {
        String email = req.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("An account with this email is already registered.");
        }

        Role role;
        try {
            role = Role.valueOf(req.getRole().trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid role. Allowed roles: STUDENT, RECRUITER.");
        }
        if (role != Role.STUDENT && role != Role.RECRUITER) {
            throw new BadRequestException("Only STUDENT or RECRUITER self-registration is permitted.");
        }

        User user = new User();
        user.setName(req.getName().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setRole(role);
        user.setPhone(req.getPhone() != null ? req.getPhone().trim() : null);
        user.setActive(true);
        user = userRepository.save(user);

        StudentProfile sp = null;
        RecruiterProfile rp = null;

        if (role == Role.STUDENT) {
            sp = new StudentProfile();
            sp.setUser(user);
            sp.setCollege(trimOrNull(req.getCollege()));
            sp.setDegree(trimOrNull(req.getDegree()));
            sp.setBranch(trimOrNull(req.getBranch()));
            sp.setGraduationYear(req.getGraduationYear());
            sp.setCgpa(req.getCgpa());
            sp.setSkills(trimOrNull(req.getSkills()));
            sp.setProfileCompletion(profileService.calculateCompletion(user, sp, false));
            sp = studentProfileRepository.save(sp);
        } else {
            rp = new RecruiterProfile();
            rp.setUser(user);
            String company = trimOrNull(req.getCompanyName());
            if (company == null) company = trimOrNull(req.getCollege()); // graceful fallback if provided
            rp.setCompanyName(company != null ? company : user.getName() + " Technologies");
            rp.setDesignation(trimOrNull(req.getDesignation()));
            rp.setLocation(trimOrNull(req.getLocation()));
            rp.setVerified(false);
            rp = recruiterProfileRepository.save(rp);
        }

        notificationService.createNotification(
            user,
            "Welcome to CareerConnect",
            "Your " + role.name().toLowerCase() + " account is ready. Complete your profile to get the best experience.",
            NotificationType.ACCOUNT,
            user.getId()
        );
        emailService.sendRegistrationConfirmation(user.getEmail(), user.getName(), role.name());

        return DtoMapper.toAuthUser(user, sp, rp);
    }

    public AuthUserResponse login(LoginRequest req, HttpServletRequest request, HttpServletResponse response) {
        String email = req.getEmail().trim().toLowerCase();
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, req.getPassword())
            );
        } catch (DisabledException | LockedException ex) {
            throw new ForbiddenException("Your account is deactivated. Please contact administrator.");
        }

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);

        CustomUserDetails principal = (CustomUserDetails) authentication.getPrincipal();
        return getUserSummary(principal.getId());
    }

    @Transactional(readOnly = true)
    public AuthUserResponse getUserSummary(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        StudentProfile sp = user.getRole() == Role.STUDENT
            ? studentProfileRepository.findByUserId(userId).orElse(null)
            : null;
        RecruiterProfile rp = user.getRole() == Role.RECRUITER
            ? recruiterProfileRepository.findByUserId(userId).orElse(null)
            : null;
        return DtoMapper.toAuthUser(user, sp, rp);
    }

    public void logout(HttpServletRequest request, HttpServletResponse response) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        new SecurityContextLogoutHandler().logout(request, response, auth);
    }

    private String trimOrNull(String s) {
        return (s == null || s.trim().isEmpty()) ? null : s.trim();
    }
}
