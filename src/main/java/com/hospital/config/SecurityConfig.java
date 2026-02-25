package com.hospital.config;

import com.hospital.model.Doctor;
import com.hospital.model.Patient;
import com.hospital.model.Receptionist;
import com.hospital.model.LabTechnician;
import com.hospital.repository.DoctorRepository;
import com.hospital.repository.PatientRepository;
import com.hospital.repository.ReceptionistRepository;
import com.hospital.repository.LabTechnicianRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;


@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final ReceptionistRepository receptionistRepository;
    private final LabTechnicianRepository labTechnicianRepository;
    private final AuthenticationSuccessHandler successHandler;

    // Admin credentials from application properties (with sensible defaults)
    @Value("${app.admin.email:admin@medconnect.org}")
    private String adminEmail;

    @Value("${app.admin.password:admin123}")
    private String adminPasswordRaw;

    public SecurityConfig(
            DoctorRepository doctorRepository,
            PatientRepository patientRepository,
            ReceptionistRepository receptionistRepository,
            LabTechnicianRepository labTechnicianRepository,
            AuthenticationSuccessHandler successHandler
    ) {
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.receptionistRepository = receptionistRepository;
        this.labTechnicianRepository = labTechnicianRepository;
        this.successHandler = successHandler;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        // Public pages (login, registration, static, etc.)
                        .requestMatchers(
                                "/",
                                "/home",
                                "/auth/**",
                                "/patient/register",
                                "/patient/forgot-password",
                                "/css/**", "/js/**", "/images/**", "/webjars/**"
                        ).permitAll()

                        // Admin area requires ADMIN role
                        .requestMatchers("/admin/**").hasRole("ADMIN")

                        // App areas require respective roles
                        .requestMatchers("/doctor/**").hasRole("DOCTOR")
                        .requestMatchers("/patient/**").hasRole("PATIENT")
                        .requestMatchers("/receptionist/**").hasRole("RECEPTIONIST")
                        .requestMatchers("/lab-tech/**").hasRole("LAB_TECH")

                        // Everything else requires authentication
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/auth/login")
                        .successHandler(successHandler)
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutRequestMatcher(new AntPathRequestMatcher("/logout"))
                        .logoutSuccessUrl("/auth/login?logout")
                        .permitAll()
                )
                .exceptionHandling(e -> e
                        .accessDeniedPage("/auth/access-denied")
                        .authenticationEntryPoint((request, response, authException) ->
                                response.sendRedirect("/auth/login?error=Please login first"))
                );

        return http.build();
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();

        provider.setUserDetailsService(email -> {
            // Admin (email+password from properties; logs in via /auth/login)
            if (email.equalsIgnoreCase(adminEmail)) {
                // Encode the raw password from properties at runtime
                String encoded = passwordEncoder().encode(adminPasswordRaw);
                return User.builder()
                        .username(adminEmail)
                        .password(encoded)
                        .roles("ADMIN")
                        .build();
            }

            // Doctor
            Doctor doctor = doctorRepository.findByEmail(email).orElse(null);
            if (doctor != null) {
                if (!doctor.isApproved()) {
                    throw new org.springframework.security.core.userdetails.UsernameNotFoundException(
                            "Doctor account not approved yet");
                }
                return User.builder()
                        .username(doctor.getEmail())
                        .password(doctor.getPassword())
                        .roles("DOCTOR")
                        .build();
            }

            // Patient
            Patient patient = patientRepository.findByEmail(email).orElse(null);
            if (patient != null) {
                return User.builder()
                        .username(patient.getEmail())
                        .password(patient.getPassword())
                        .roles("PATIENT")
                        .build();
            }

            // Receptionist
            Receptionist receptionist = receptionistRepository.findByEmail(email).orElse(null);
            if (receptionist != null) {
                if (!Boolean.TRUE.equals(receptionist.getActive())) {
                    throw new org.springframework.security.core.userdetails.UsernameNotFoundException(
                            "Receptionist account is inactive");
                }
                if (!Boolean.TRUE.equals(receptionist.getApproved())) {
                    throw new org.springframework.security.core.userdetails.UsernameNotFoundException(
                            "Receptionist account not approved yet");
                }
                return User.builder()
                        .username(receptionist.getEmail())
                        .password(receptionist.getPassword())
                        .roles("RECEPTIONIST")
                        .build();
            }

            // Lab Technician
            LabTechnician labTech = labTechnicianRepository.findByEmail(email).orElse(null);
            if (labTech != null) {
                if (!Boolean.TRUE.equals(labTech.getActive())) {
                    throw new org.springframework.security.core.userdetails.UsernameNotFoundException(
                            "Lab Technician account is inactive");
                }
                if (!Boolean.TRUE.equals(labTech.getApproved())) {
                    throw new org.springframework.security.core.userdetails.UsernameNotFoundException(
                            "Lab Technician account not approved yet");
                }
                return User.builder()
                        .username(labTech.getEmail())
                        .password(labTech.getPassword())
                        .roles("LAB_TECH")
                        .build();
            }

            // Not found
            throw new org.springframework.security.core.userdetails.UsernameNotFoundException(
                    "No user found with email: " + email);
        });

        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
