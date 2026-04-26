package murraco.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import murraco.dto.ApiResponse;
import murraco.dto.AuthResponse;
import murraco.dto.RefreshTokenRequest;
import murraco.dto.UserDataDTO;
import murraco.exception.CustomException;
import murraco.model.AppUser;
import murraco.security.JwtTokenProvider;
import murraco.service.AuthService;
import murraco.service.UserService;
import org.modelmapper.ModelMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Authentication and authorization endpoints")
public class AuthController {

  private final AuthService authService;
  private final UserService userService;
  private final JwtTokenProvider jwtTokenProvider;
  private final ModelMapper modelMapper;

  @PostMapping("/register")
  @Operation(summary = "Register a new user", description = "Create a new user account and return authentication tokens")
  public ResponseEntity<ApiResponse<String>> register(@Valid @RequestBody UserDataDTO userDataDTO) {
    AppUser appUser = modelMapper.map(userDataDTO, AppUser.class);
    try {
        authService.registerUser(appUser);
    } catch (Exception e) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(ApiResponse.error("Registration failed: " + e.getMessage()));
    }
    
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(ApiResponse.success("User registered successfully"));
  }

  @PostMapping("/login")
  @Operation(summary = "Login user", description = "Authenticate with username and password to get access and refresh tokens")
  public ResponseEntity<ApiResponse<AuthResponse>> login(
      @RequestParam String username,
      @RequestParam String password) {
    
    AuthResponse authResponse = authService.authenticateUser(username, password);
    return ResponseEntity.ok(ApiResponse.success(authResponse, "Login successful"));
  }

  @PostMapping("/refresh")
  @Operation(summary = "Refresh access token", description = "Get a new access token using a valid refresh token")
  public ResponseEntity<ApiResponse<AuthResponse>> refreshToken(@Valid @RequestBody RefreshTokenRequest request) {
    AuthResponse authResponse = authService.refreshAccessToken(request.getRefreshToken());
    return ResponseEntity.ok(ApiResponse.success(authResponse, "Token refreshed successfully"));
  }

  @GetMapping("/me")
  @PreAuthorize("isAuthenticated()")
  @SecurityRequirement(name = "bearerAuth")
  @Operation(summary = "Get current user", description = "Get information about the currently authenticated user")
  public ResponseEntity<ApiResponse<Object>> getCurrentUser(HttpServletRequest request) {
    AppUser user = userService.whoami(request);
    return ResponseEntity.ok(ApiResponse.success(user, "User retrieved successfully"));
  }

  @PostMapping("/logout")
  @PreAuthorize("isAuthenticated()")
  @SecurityRequirement(name = "bearerAuth")
  @Operation(summary = "Logout user", description = "Revoke all refresh tokens for current user")
  public ResponseEntity<ApiResponse<Void>> logout(HttpServletRequest request) {
    String token = jwtTokenProvider.resolveToken(request);
    if (token == null) {
      throw new CustomException("Missing or invalid Authorization header", HttpStatus.UNAUTHORIZED);
    }

    String username = jwtTokenProvider.getUsername(token);
    AppUser user = userService.search(username);
    
    authService.logoutUser(user.getId());
    return ResponseEntity.ok(ApiResponse.success(null, "Logout successful"));
  }

  @PostMapping("/revoke")
  @PreAuthorize("isAuthenticated()")
  @SecurityRequirement(name = "bearerAuth")
  @Operation(summary = "Revoke refresh token", description = "Revoke a specific refresh token")
  public ResponseEntity<ApiResponse<Void>> revokeToken(@RequestBody RefreshTokenRequest request) {
    authService.revokeRefreshToken(request.getRefreshToken());
    return ResponseEntity.ok(ApiResponse.success(null, "Refresh token revoked successfully"));
  }
}

