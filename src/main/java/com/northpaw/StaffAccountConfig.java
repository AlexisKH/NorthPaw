package com.northpaw;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class StaffAccountConfig {

    @Bean
    public CommandLineRunner createStaff(
            AppUserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        return args -> {
            if (!userRepository.existsByUsername("staff")) {
                AppUser staff = new AppUser();
                staff.setUsername("staff");
                staff.setPassword(passwordEncoder.encode("Staff123!"));
                staff.setRole("STAFF");

                userRepository.save(staff);

                System.out.println("Staff account created!");
            }
        };
    }
}
