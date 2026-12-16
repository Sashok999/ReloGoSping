package ru.mirea.relogo.dto;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.*;
import ru.mirea.relogo.domain.*;

public final class AccountDto {
  private AccountDto() {}

  public record Login(@NotBlank @Email @Size(max = 254) String username,
                      @NotBlank @Size(max = 72) String password) {}

  public record Refresh(@NotBlank @Size(max = 128) String refreshToken) {}

  public record ChangePassword(@NotBlank @Size(max = 72) String currentPassword,
                               @NotBlank @Size(min = 8, max = 72) String newPassword) {}

  public record CreateUser(@NotBlank @Email @Size(max = 254) String username,
                           @NotBlank @Size(max = 150) String name,
                           @NotEmpty Set<@NotNull Role> roles,
                           @NotBlank @Size(min = 8, max = 72) String temporaryPassword) {}

  public record UpdateUser(@NotBlank @Email @Size(max = 254) String username,
                           @NotBlank @Size(max = 150) String name,
                           @NotEmpty Set<@NotNull Role> roles,
                           @NotNull Boolean active,
                           @NotNull @PositiveOrZero Long version) {}

  public record ResetPassword(@NotBlank @Size(min = 8, max = 72) String temporaryPassword) {}

  public record Profile(UUID id, String username, String name, Set<Role> roles,
                        boolean active, boolean mustChangePassword, long version) {
    public static Profile from(UserAccount user) {
      return new Profile(user.getId(), user.getEmail(), user.getName(), Set.copyOf(user.getRoles()),
          user.isActive(), user.isMustChangePassword(), user.getVersion());
    }
  }

  public record Tokens(String accessToken, String tokenType, Instant expiresAt,
                       String refreshToken, boolean mustChangePassword) {}
}
