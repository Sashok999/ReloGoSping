package ru.mirea.relogo.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.ArrayList;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import ru.mirea.relogo.dto.AccountDto.Profile;
import ru.mirea.relogo.service.AuthService;

@RequiredArgsConstructor
public class JwtFilter extends OncePerRequestFilter {
  private final AuthService auth;

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
      FilterChain chain) throws ServletException, IOException {
    String header = request.getHeader("Authorization");
    if (header != null && header.regionMatches(true, 0, "Bearer ", 0, 7)) {
      try {
        auth.authenticate(header.substring(7)).ifPresent(this::login);
      } catch (JwtException | IllegalArgumentException ex) {
        SecurityContextHolder.clearContext();
      }
    }
    chain.doFilter(request, response);
  }

  private void login(Profile user) {
    var authorities = new ArrayList<SimpleGrantedAuthority>();
    if (!user.mustChangePassword())
      for (var role : user.roles()) authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
    SecurityContextHolder.getContext().setAuthentication(
        UsernamePasswordAuthenticationToken.authenticated(user, null, authorities));
  }
}
