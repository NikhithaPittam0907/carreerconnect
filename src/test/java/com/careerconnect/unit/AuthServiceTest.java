package com.careerconnect.unit;

import com.careerconnect.dto.AuthUserResponse;
import com.careerconnect.dto.LoginRequest;
import com.careerconnect.dto.RegisterRequest;
import com.careerconnect.exception.BadRequestException;
import com.careerconnect.exception.DuplicateResourceException;
import com.careerconnect.model.Role;
import com.careerconnect.model.StudentProfile;
import com.careerconnect.model.User;
import com.careerconnect.repository.RecruiterProfileRepository;
import com.careerconnect.repository.StudentProfileRepository;
import com.careerconnect.repository.UserRepository;
import com.careerconnect.security.CustomUserDetails;
import com.careerconnect.service.AuthService;
import com.careerconnect.service.EmailService;
import com.careerconnect.service.NotificationService;
import com.careerconnect.service.ProfileService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private StudentProfileRepository studentProfileRepository;
    @Mock private RecruiterProfileRepository recruiterProfileRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private SecurityContextRepository securityContextRepository;
    @Mock private ProfileService profileService;
    @Mock private NotificationService notificationService;
    @Mock private EmailService emailService;

    @InjectMocks private AuthService authService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void register_studentSuccess_createsProfileAndNotifies() {
        RegisterRequest req = new RegisterRequest();
        req.setName("Aarav Mehta");
        req.setEmail("aarav@college.edu");
        req.setPassword("Pass@123");
        req.setRole("STUDENT");
        req.setCollege("NIT");
        req.setCgpa(8.7);

        when(userRepository.existsByEmailIgnoreCase("aarav@college.edu")).thenReturn(false);
        when(passwordEncoder.encode("Pass@123")).thenReturn("$2a$encoded");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(10L);
            return u;
        });
        when(profileService.calculateCompletion(any(), any(), eq(false))).thenReturn(45);
        when(studentProfileRepository.save(any(StudentProfile.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthUserResponse res = authService.register(req);

        assertEquals(10L, res.getId());
        assertEquals(Role.STUDENT, res.getRole());
        verify(studentProfileRepository).save(any(StudentProfile.class));
        verify(notificationService).createNotification(any(), any(), any(), any(), eq(10L));
        verify(emailService).sendRegistrationConfirmation("aarav@college.edu", "Aarav Mehta", "STUDENT");
    }

    @Test
    void register_duplicateEmail_throwsConflict() {
        RegisterRequest req = new RegisterRequest();
        req.setName("Dup");
        req.setEmail("dup@college.edu");
        req.setPassword("Pass@123");
        req.setRole("STUDENT");

        when(userRepository.existsByEmailIgnoreCase("dup@college.edu")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> authService.register(req));
        verify(userRepository, never()).save(any());
    }

    @Test
    void register_adminRoleBlocked_throwsBadRequest() {
        RegisterRequest req = new RegisterRequest();
        req.setName("Evil");
        req.setEmail("evil@college.edu");
        req.setPassword("Pass@123");
        req.setRole("ADMIN");

        when(userRepository.existsByEmailIgnoreCase("evil@college.edu")).thenReturn(false);

        assertThrows(BadRequestException.class, () -> authService.register(req));
    }

    @Test
    void login_validCredentials_persistsContextAndReturnsUser() {
        LoginRequest req = new LoginRequest();
        req.setEmail("aarav@college.edu");
        req.setPassword("Pass@123");

        User u = new User();
        u.setId(10L);
        u.setName("Aarav");
        u.setEmail("aarav@college.edu");
        u.setPassword("hash");
        u.setRole(Role.STUDENT);
        u.setActive(true);

        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(new CustomUserDetails(u));
        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(userRepository.findById(10L)).thenReturn(Optional.of(u));
        when(studentProfileRepository.findByUserId(10L)).thenReturn(Optional.empty());

        AuthUserResponse res = authService.login(req, mock(HttpServletRequest.class), mock(HttpServletResponse.class));

        assertEquals("aarav@college.edu", res.getEmail());
        verify(securityContextRepository).saveContext(any(), any(), any());
    }

    @Test
    void login_invalidCredentials_propagatesAuthException() {
        LoginRequest req = new LoginRequest();
        req.setEmail("aarav@college.edu");
        req.setPassword("wrong");

        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("Bad"));

        assertThrows(BadCredentialsException.class,
            () -> authService.login(req, mock(HttpServletRequest.class), mock(HttpServletResponse.class)));
    }
}
