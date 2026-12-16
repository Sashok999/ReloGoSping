package ru.mirea.relogo.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import ru.mirea.relogo.dto.AccountDto.*;
import ru.mirea.relogo.security.CurrentUser;
import ru.mirea.relogo.service.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
  private final AuthService auth;
  private final UserService users;

  @PostMapping("/login")
  @SecurityRequirements
  public Tokens login(@Valid @RequestBody Login request) {
    return auth.login(request);
  }

  @PostMapping("/refresh")
  @SecurityRequirements
  public Tokens refresh(@Valid @RequestBody Refresh request) {
    return auth.refresh(request);
  }

  @PostMapping("/logout")
  @SecurityRequirements
  public void logout(@Valid @RequestBody Refresh request) {
    auth.logout(request);
  }

  @GetMapping("/me")
  public Profile me() {
    return CurrentUser.get();
  }

  @PostMapping("/change-password")
  public void change(@Valid @RequestBody ChangePassword request) {
    users.change(request);
  }
}
