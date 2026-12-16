package ru.mirea.relogo.gall.dto;

import java.util.UUID;
import ru.mirea.relogo.gall.domain.Client;

public record ClientResponse(
    UUID id, String name, String phone, String email, boolean enabled, long version) {
  public static ClientResponse from(Client c) {
    return new ClientResponse(
        c.getId(), c.getName(), c.getPhone(), c.getEmail(), c.isEnabled(), c.getVersion());
  }
}
