package ru.mirea.relogo.controller;

import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import ru.mirea.relogo.common.PageResponse;
import ru.mirea.relogo.dto.AccountDto.*;
import ru.mirea.relogo.service.UserService;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class UserController {
  private final UserService users;

  @GetMapping
  public PageResponse<Profile> list(@RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "20") int size) {
    return users.list(page, size);
  }

  @PostMapping
  public Profile create(@Valid @RequestBody CreateUser request) {
    return users.create(request);
  }

  @PutMapping("/{id}")
  public Profile update(@PathVariable UUID id, @Valid @RequestBody UpdateUser request) {
    return users.update(id, request);
  }

  @PostMapping("/{id}/reset-password")
  public void reset(@PathVariable UUID id, @Valid @RequestBody ResetPassword request) {
    users.reset(id, request);
  }
}
