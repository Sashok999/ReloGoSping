package ru.mirea.relogo;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.*;

@org.junit.jupiter.api.TestInstance(org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS)
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OpenApiAccessTest {
  @Autowired MockMvc mvc;
  @Autowired ObjectMapper json;

  JsonNode call(String method, String path, Object data, int code) throws Exception {
    var req =
        switch (method) {
          case "POST" -> post(path);
          case "PUT" -> put(path);
          case "DELETE" -> delete(path);
          default -> get(path);
        };
    if (token != null) req.header("Authorization", "Bearer " + token);
    if (data != null) req.contentType("application/json").content(json.writeValueAsBytes(data));
    var res =
        mvc.perform(req)
            .andExpect(status().is(code))
            .andExpect(header().exists("X-Correlation-ID"))
            .andReturn()
            .getResponse();
    return res.getContentAsByteArray().length == 0
        ? json.nullNode()
        : json.readTree(res.getContentAsString(StandardCharsets.UTF_8));
  }

  Map<String, Object> order() throws Exception {
    return new HashMap<>(
        Map.of(
            "orderNumber",
            "TEST-" + UUID.randomUUID(),
            "clientId",
            call("GET", "/api/clients", null, 200).get(0).path("id").asText(),
            "foremanId",
            call("GET", "/api/employees", null, 200).get(0).path("id").asText(),
            "startAddress",
            "Адрес А",
            "endAddress",
            "Адрес Б",
            "description",
            "Переезд",
            "mass",
            1200,
            "fragile",
            true,
            "status",
            "IN_PROCESSING",
            "tags",
            List.of("тест")));
  }

  @Test
  void authenticationAndDocs() throws Exception {
    mvc.perform(options("/api/orders")
        .header("Origin", "http://localhost:8080")
        .header("Access-Control-Request-Method", "POST")
        .header("Access-Control-Request-Headers", "authorization,content-type"))
        .andExpect(status().isOk());
    var docs = call("GET", "/v3/api-docs", null, 200);
    assertTrue(docs.path("components").path("securitySchemes").has("bearerAuth"));
    assertTrue(docs.path("security").get(0).has("bearerAuth"));
    assertEquals("[]", docs.path("paths").path("/api/auth/login").path("post").path("security").toString());
    mvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());
    mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    call("GET", "/actuator/health", null, 200);
    call("POST", "/api/auth/login", Map.of("username","admin@example.org","password","wrong"), 401);
    for (String endpoint : List.of("/api/orders", "/api/admin/audit", "/api/analytics/summary",
        "/api/employees", "/api/clients", "/api/auth/me")) {
      call("GET", endpoint, null, 401);
    }
    mvc.perform(post("/api/orders")).andExpect(status().isUnauthorized());
    mvc.perform(get("/api/orders").header("Authorization", "Bearer invalid"))
        .andExpect(status().isUnauthorized());
    login();
    assertEquals("admin@example.org", call("GET", "/api/auth/me", null, 200).path("username").asText());
    call("GET", "/api/admin/audit", null, 200);
    call("GET", "/api/orders/" + UUID.randomUUID(), null, 404);
    call("GET", "/api/analytics/summary", null, 200);
    var parts = token.split("\\.");
    token = parts[0] + "." + parts[1] + "." + (parts[2].startsWith("a") ? "b" : "a") + parts[2].substring(1);
    call("GET", "/api/orders", null, 401);
  }

  @Test
  void expiredTokenIsRejected() throws Exception {
    var key = io.jsonwebtoken.security.Keys.hmacShaKeyFor(java.util.HexFormat.of().parseHex(
        "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"));
    token = io.jsonwebtoken.Jwts.builder().issuer("relogo").subject("admin@example.org")
        .expiration(new Date(System.currentTimeMillis() - 60000)).signWith(key).compact();
    call("GET", "/api/auth/me", null, 401);
  }

  private String token;

  @org.junit.jupiter.api.BeforeEach
  void clearToken() {
    token = null;
  }

  @org.junit.jupiter.api.BeforeAll
  void activateAdmin() throws Exception {
    var first = call("POST", "/api/auth/login",
        Map.of("username", "admin@example.org", "password", "Test-only-pass1!"), 200);
    assertTrue(first.path("mustChangePassword").asBoolean());
    token = first.path("accessToken").asText();
    call("GET", "/api/orders", null, 403);
    call("POST", "/api/auth/change-password",
        Map.of("currentPassword", "Test-only-pass1!", "newPassword", "Permanent1!"), 200);
    call("GET", "/api/auth/me", null, 401);
  }

  private void login() throws Exception {
    var response = call("POST", "/api/auth/login",
        Map.of("username", "admin@example.org", "password", "Permanent1!"), 200);
    assertEquals("Bearer", response.path("tokenType").asText());
    token = response.path("accessToken").asText();
  }

  @Test
  void orderWorkflow() throws Exception {
    login();
    var body = order();
    var saved = call("POST", "/api/orders", body, 200);
    String id = saved.path("id").asText();
    assertEquals("HIGH", saved.path("complexity").asText());
    body.put("version", 0);
    body.put("mass", 200);
    body.put("fragile", false);
    var updated = call("PUT", "/api/orders/" + id, body, 200);
    assertEquals("LOW", updated.path("complexity").asText());
    call("PUT", "/api/orders/" + id, body, 409);
    body.put("version", 1);
    body.put("mass", 0);
    call("PUT", "/api/orders/" + id, body, 400);
    var note =
        call("POST", "/api/orders/" + id + "/notes", Map.of("text", "Текст", "pinned", true), 200);
    assertEquals("Администратор", note.path("author").asText());
    var audit = call("GET", "/api/admin/audit?q=note_create", null, 200);
    assertEquals("admin@example.org", audit.path("content").get(0).path("actor").asText());
    call(
        "PUT",
        "/api/orders/" + id + "/notes/" + note.path("id").asText(),
        Map.of("text", "Правка", "pinned", false, "version", 0),
        200);
    call("GET", "/api/orders/" + id + "/notes", null, 200);
    var bulk =
        call(
            "POST",
            "/api/orders/bulk",
            Map.of(
                "action",
                "ADD_TAG",
                "tag",
                "общий",
                "items",
                List.of(Map.of("id", id, "version", 1))),
            200);
    assertTrue(bulk.get(0).path("success").asBoolean());
    var current = call("GET", "/api/orders/" + id, null, 200);
    var archived =
        call(
            "DELETE",
            "/api/orders/" + id + "?version=" + current.path("version").asLong(),
            null,
            200);
    assertTrue(archived.path("archived").asBoolean());
    var restored =
        call(
            "POST",
            "/api/orders/" + id + "/restore?version=" + archived.path("version").asLong(),
            null,
            200);
    assertFalse(restored.path("archived").asBoolean());
    archived =
        call(
            "DELETE",
            "/api/orders/" + id + "?version=" + restored.path("version").asLong(),
            null,
            200);
    call(
        "DELETE",
        "/api/orders/" + id + "/permanent?version=" + archived.path("version").asLong(),
        null,
        200);
    call("GET", "/api/orders/" + id, null, 404);
  }

  @Test
  void referencesAndFilters() throws Exception {
    login();
    var c =
        call(
            "POST",
            "/api/clients",
            Map.of(
                "name",
                "Клиент",
                "phone",
                "+79001112233",
                "email",
                "test@example.org",
                "enabled",
                true),
            200);
    call(
        "PUT",
        "/api/clients/" + c.path("id").asText(),
        Map.of(
            "name",
            "Клиент",
            "phone",
            "+79001112233",
            "email",
            "test@example.org",
            "enabled",
            false,
            "version",
            0),
        200);
    var e =
        call(
            "POST",
            "/api/employees",
            Map.of(
                "fullName",
                "Бригадир",
                "phone",
                "+79001112233",
                "role",
                "FOREMAN",
                "salary",
                50000,
                "enabled",
                true),
            200);
    call(
        "PUT",
        "/api/employees/" + e.path("id").asText(),
        Map.of(
            "fullName",
            "Бригадир",
            "phone",
            "+79001112233",
            "role",
            "FOREMAN",
            "salary",
            60000,
            "enabled",
            true,
            "version",
            0),
        200);
    call("GET", "/api/orders?massOp=GT&mass=300&sort=mass,desc&size=1", null, 200);
    call("GET", "/api/orders?size=101", null, 400);
  }

  @Test
  void importExport() throws Exception {
    login();
    var body = order();
    call("POST", "/api/orders", body, 200);
    String number = body.get("orderNumber").toString();
    byte[] raw =
        mvc.perform(get("/api/orders/export?q=" + number).header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsByteArray();
    byte[] copy =
        new String(raw, StandardCharsets.UTF_8)
            .replace(number, number + "-COPY")
            .getBytes(StandardCharsets.UTF_8);
    var response =
        mvc.perform(
                multipart("/api/orders/import/preview")
                    .file(new MockMultipartFile("file", "orders.csv", "text/csv", copy))
                    .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse();
    var preview = json.readTree(response.getContentAsString(StandardCharsets.UTF_8));
    assertEquals(1, preview.path("validRows").asInt());
    var result =
        call(
            "POST",
            "/api/orders/import/apply",
            Map.of("previewId", preview.path("previewId").asText()),
            200);
    assertEquals(1, result.path("successful").asInt());
    call(
        "POST",
        "/api/orders/import/apply",
        Map.of("previewId", preview.path("previewId").asText()),
        400);
  }

  @Test
  void refreshAndLogout() throws Exception {
    var login = call("POST", "/api/auth/login",
        Map.of("username", "admin@example.org", "password", "Permanent1!"), 200);
    var first = Map.of("refreshToken", login.path("refreshToken").asText());
    var rotated = call("POST", "/api/auth/refresh", first, 200);
    assertNotEquals(login.get("accessToken"), rotated.get("accessToken"));
    call("POST", "/api/auth/refresh", first, 401);
    token = rotated.path("accessToken").asText();
    call("GET", "/api/auth/me", null, 200);
    var second = Map.of("refreshToken", rotated.path("refreshToken").asText());
    call("POST", "/api/auth/logout", second, 200);
    call("GET", "/api/auth/me", null, 401);
    call("POST", "/api/auth/refresh", second, 401);
  }

  @Test
  void userLifecycleAndRoles() throws Exception {
    login();
    String admin = token;
    String users = "/api/admin/users";
    String email = "staff@example.org";
    var created = call("POST", users, Map.of("username", email, "name", "Сотрудник",
        "roles", List.of("VIEWER"), "temporaryPassword", "Temporary1!"), 200);
    String path = users + "/" + created.path("id").asText();
    assertFalse(created.toString().contains("asswordHash"));
    assertFalse(created.toString().contains("Temporary1!"));
    call("GET", users + "?size=1", null, 200);
    token = call("POST", "/api/auth/login",
        Map.of("username", email, "password", "Temporary1!"), 200).path("accessToken").asText();
    call("GET", "/api/orders", null, 403);
    call("POST", "/api/auth/change-password",
        Map.of("currentPassword", "Temporary1!", "newPassword", "weakpass"), 400);
    call("POST", "/api/auth/change-password",
        Map.of("currentPassword", "Temporary1!", "newPassword", "Permanent2!"), 200);
    var credentials = Map.of("username", email, "password", "Permanent2!");
    token = call("POST", "/api/auth/login", credentials, 200).path("accessToken").asText();
    var profile = call("GET", "/api/auth/me", null, 200);
    call("GET", "/api/orders", null, 200);
    call("POST", "/api/orders", order(), 403);
    call("GET", users, null, 403);
    call("GET", "/api/admin/audit", null, 403);
    String old = token;
    token = admin;
    call("PUT", path, Map.of("username", email, "name", "Редактор", "active", true,
        "roles", List.of("EDITOR"), "version", profile.path("version").asLong()), 200);
    token = old;
    call("GET", "/api/auth/me", null, 401);
    token = call("POST", "/api/auth/login", credentials, 200).path("accessToken").asText();
    var saved = call("POST", "/api/orders", order(), 200);
    call("DELETE", "/api/orders/" + saved.path("id").asText() + "/permanent?version=0", null, 403);
    call("POST", "/api/clients", Map.of(), 403);
    call("POST", "/api/employees", Map.of(), 403);
    old = token;
    token = admin;
    call("POST", path + "/reset-password", Map.of("temporaryPassword", "Temporary2!"), 200);
    token = old;
    call("GET", "/api/auth/me", null, 401);
    call("POST", "/api/auth/login", credentials, 401);
    var reset = Map.of("username", email, "password", "Temporary2!");
    token = call("POST", "/api/auth/login", reset, 200).path("accessToken").asText();
    profile = call("GET", "/api/auth/me", null, 200);
    assertTrue(profile.path("mustChangePassword").asBoolean());
    token = admin;
    call("PUT", path, Map.of("username", email, "name", "Редактор", "active", false,
        "roles", List.of("EDITOR"), "version", profile.path("version").asLong()), 200);
    call("POST", "/api/auth/login", reset, 401);
  }

  @Test
  void locksAfterFiveFailures() throws Exception {
    login();
    String email = "locked@example.org";
    call("POST", "/api/admin/users", Map.of("username", email, "name", "Тест",
        "roles", List.of("VIEWER"), "temporaryPassword", "Temporary1!"), 200);
    token = null;
    for (int i = 0; i < 5; i++)
      call("POST", "/api/auth/login", Map.of("username", email, "password", "bad"), 401);
    call("POST", "/api/auth/login", Map.of("username", email, "password", "Temporary1!"), 401);
  }

  @Test
  void searchAndFilters() throws Exception {
    login();
    var request = order();
    var saved = call("POST", "/api/orders", request, 200);
    String filter = "/api/orders?q=" + request.get("orderNumber") + "&massOp=GT&mass=300"
        + "&fragile=true&complexity=HIGH&status=IN_PROCESSING&clientId=" + request.get("clientId")
        + "&tag=тест&archived=false";
    var found = call("GET", filter, null, 200);
    assertEquals(1, found.path("totalElements").asInt());
    assertEquals(saved.get("id"), found.path("content").get(0).get("id"));
    assertEquals(0, call("GET", filter.replace("GT", "LT"), null, 200).path("totalElements").asInt());
  }
}
