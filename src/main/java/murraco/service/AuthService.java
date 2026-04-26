package murraco.service;

import murraco.dto.ApiResponse;
import murraco.dto.AuthResponse;
import murraco.dto.UserResponseDTO;
import murraco.exception.CustomException;
import murraco.model.AppUser;
import murraco.model.RefreshToken;
import murraco.repository.UserRepository;
import murraco.security.JwtTokenProvider;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
@Transactional
public class AuthService {

  private static final Logger log = LoggerFactory.getLogger(AuthService.class);

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final JwtTokenProvider jwtTokenProvider;
  private final RefreshTokenService refreshTokenService;
  private final AuthenticationManager authenticationManager;
  private final ModelMapper modelMapper;

  @Autowired
  public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, 
                     JwtTokenProvider jwtTokenProvider, RefreshTokenService refreshTokenService,
                     AuthenticationManager authenticationManager, ModelMapper modelMapper) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
    this.jwtTokenProvider = jwtTokenProvider;
    this.refreshTokenService = refreshTokenService;
    this.authenticationManager = authenticationManager;
    this.modelMapper = modelMapper;
  }

  /**
   * Register a new user
   */
  public void registerUser(AppUser appUser) {
    if (userRepository.existsByUsername(appUser.getUsername())) {
      throw new CustomException("Username is already in use", HttpStatus.UNPROCESSABLE_ENTITY);
    }
    
    if (userRepository.existsByEmail(appUser.getEmail())) {
      throw new CustomException("Email is already in use", HttpStatus.UNPROCESSABLE_ENTITY);
    }

    try{
        appUser.setPassword(passwordEncoder.encode(appUser.getPassword()));
        userRepository.save(appUser);
    } catch (Exception e) {
        log.error("Error registering user: {}", e.getMessage());
        throw new CustomException("Registration failed: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
    }
  }

  /**
   * Authenticate user and return tokens
   */
  public AuthResponse authenticateUser(String username, String password) {
    try {
      authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(username, password));
      AppUser user = userRepository.findByUsername(username);
      
      if (user == null) {
        throw new CustomException("User not found", HttpStatus.NOT_FOUND);
      }

      // Update last login time
      user.setLastLogin(java.time.LocalDateTime.now());
      userRepository.save(user);
      
      log.info("User authenticated: {}", username);
      return generateAuthResponse(user);
    } catch (AuthenticationException e) {
      throw new CustomException("Invalid username/password supplied", HttpStatus.UNPROCESSABLE_ENTITY);
    }
  }

  /**
   * Refresh access token using refresh token
   */
  public AuthResponse refreshAccessToken(String refreshTokenString) {
    RefreshToken refreshToken = refreshTokenService.validateRefreshToken(refreshTokenString);
    AppUser user = refreshToken.getUser();

    // Create new access token
    String newAccessToken = jwtTokenProvider.createAccessToken(user.getUsername(), user.getAppUserRoles());
    
    UserResponseDTO userDTO = modelMapper.map(user, UserResponseDTO.class);

    return AuthResponse.builder()
        .accessToken(newAccessToken)
        .refreshToken(refreshTokenString)
        .expiresIn(900000L) // 15 minutes
        .user(userDTO)
        .build();
  }

  /**
   * Logout user by revoking all refresh tokens
   */
  public void logoutUser(Integer userId) {
    refreshTokenService.revokeAllUserTokens(userId);
    log.info("User logged out: {}", userId);
  }

  /**
   * Revoke a specific refresh token
   */
  public void revokeRefreshToken(String token) {
    refreshTokenService.revokeRefreshToken(token);
  }

  /**
   * Generate complete auth response with tokens and user info
   */
  private AuthResponse generateAuthResponse(AppUser user) {
    String accessToken = jwtTokenProvider.createAccessToken(user.getUsername(), user.getAppUserRoles());
    RefreshToken refreshToken = refreshTokenService.generateRefreshToken(user);
    
    UserResponseDTO userDTO = modelMapper.map(user, UserResponseDTO.class);

    return AuthResponse.builder()
        .accessToken(accessToken)
        .refreshToken(refreshToken.getToken())
        .expiresIn(900000L) // 15 minutes
        .user(userDTO)
        .build();
  }
}

