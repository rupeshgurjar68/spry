package com.library.lms.config;

import com.library.lms.model.AppUser;
import com.library.lms.model.Role;
import com.library.lms.repository.AppUserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {
    @Bean
    CommandLineRunner initUsers(AppUserRepository appUserRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            if (appUserRepository.findByUsername("admin").isEmpty()) {
                AppUser admin = new AppUser();
                admin.setUsername("admin");
                admin.setPassword(passwordEncoder.encode("admin123"));
                admin.setRole(Role.ADMIN);
                appUserRepository.save(admin);
            }
            if (appUserRepository.findByUsername("member").isEmpty()) {
                AppUser member = new AppUser();
                member.setUsername("member");
                member.setPassword(passwordEncoder.encode("member123"));
                member.setRole(Role.MEMBER);
                appUserRepository.save(member);
            }
        };
    }
}
