package ru.mirea.relogo.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.*;
import ru.mirea.relogo.service.UserService;

@Configuration
public class Bootstrap {
  @Bean
  ApplicationRunner createAdmin(UserService users, @Value("${ADMIN_PASSWORD}") String password) {
    return args -> users.bootstrap("admin@example.org", password);
  }
}
