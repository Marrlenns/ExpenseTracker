package ru.expensetracker.security;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import ru.expensetracker.user.User;
import ru.expensetracker.user.UserService;

@RestController
@Tag(name = "Аутентификация")
public class AuthApiController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserService userService;
    private final CurrentUser currentUser;

    public AuthApiController(AuthenticationManager authenticationManager, JwtService jwtService,
                             UserService userService, CurrentUser currentUser) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userService = userService;
        this.currentUser = currentUser;
    }

    public record LoginRequest(@NotBlank String email, @NotBlank String password) {
    }

    public record RegisterRequest(@NotBlank @Email String email, @NotBlank @Size(min = 6) String password,
                                  @NotBlank String displayName) {
    }

    public record TokenResponse(String accessToken, String tokenType, long expiresIn) {
    }

    public record UserResponse(Long id, String email, String displayName, String currency) {
        static UserResponse of(User u) {
            return new UserResponse(u.getId(), u.getEmail(), u.getDisplayName(), u.getCurrency());
        }
    }

    @Operation(summary = "Получить JWT-токен по email и паролю")
    @PostMapping("/api/v1/auth/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        try {
            Authentication auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.email(), request.password()));
            String token = jwtService.issueToken((AppUserDetails) auth.getPrincipal());
            return new TokenResponse(token, "Bearer", jwtService.ttlSeconds());
        } catch (BadCredentialsException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Неверный email или пароль");
        }
    }

    @Operation(summary = "Регистрация нового пользователя")
    @PostMapping("/api/v1/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return UserResponse.of(userService.register(request.email(), request.password(), request.displayName()));
    }

    @Operation(summary = "Текущий пользователь")
    @GetMapping("/api/v1/users/me")
    public UserResponse me() {
        return UserResponse.of(userService.get(currentUser.id()));
    }
}
