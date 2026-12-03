
package com.campus.lostfound;

import com.campus.lostfound.model.UserAccount;
import com.campus.lostfound.repository.UserAccountRepository;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootApplication
public class CampusLostFoundApplication {

    public static void main(String[] args) {
        SpringApplication.run(CampusLostFoundApplication.class, args);
    }

    @Bean
    CommandLineRunner createInitialAdmin(
            UserAccountRepository users,
            PasswordEncoder encoder) {

        return args -> {
            String email = "admin@gmail.com";

            if (!users.existsByEmailIgnoreCase(email)) {
                UserAccount admin = new UserAccount();
                admin.setFullName("Campus Admin");
                admin.setEmail(email);
                admin.setPassword(encoder.encode("Admin@123"));
                admin.setRole("ADMIN");
                admin.setActive(true);

                users.save(admin);
                System.out.println("Initial admin account created.");
            }
        };
    }
}
