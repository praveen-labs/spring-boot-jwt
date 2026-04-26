package murraco.service;

import murraco.exception.CustomException;
import murraco.model.AppUser;
import murraco.model.RefreshToken;
import murraco.repository.RefreshTokenRepository;
import murraco.security.JwtTokenProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class RefreshTokenService {

  private final RefreshTokenRepository refreshTokenRepository;
  private final JwtTokenProvider jwtTokenProvider;

  @Autowired
  public RefreshTokenService(RefreshTokenRepository refreshTokenRepository, JwtTokenProvider jwtTokenProvider) {
    this.refreshTokenRepository = refreshTokenRepository;
    this.jwtTokenProvider = jwtTokenProvider;
  }

  /**
   * Generate a new refresh token for a user
   */
  public RefreshToken generateRefreshToken(AppUser user) {
    String tokenString = jwtTokenProvider.createRefreshToken(user.getUsername());
    
    RefreshToken refreshToken = RefreshToken.builder()
        .token(tokenString)
        .user(user)
        .expiryDate(LocalDateTime.now().plusDays(30))
        .isRevoked(false)
        .build();
    
    return refreshTokenRepository.save(refreshToken);
  }

  /**
   * Validate if a refresh token is valid and not expired/revoked
   */
  public RefreshToken validateRefreshToken(String token) {
    return refreshTokenRepository.findByToken(token)
        .filter(rt -> !rt.getIsRevoked())
        .filter(rt -> rt.getExpiryDate().isAfter(LocalDateTime.now()))
        .orElseThrow(() -> new CustomException("Invalid or expired refresh token", HttpStatus.UNAUTHORIZED));
  }

  /**
   * Revoke a single refresh token
   */
  @Transactional
  public void revokeRefreshToken(String token) {
    RefreshToken refreshToken = refreshTokenRepository.findByToken(token)
        .orElseThrow(() -> new CustomException("Refresh token not found", HttpStatus.NOT_FOUND));
    
    refreshToken.setIsRevoked(true);
    refreshTokenRepository.save(refreshToken);
  }

  /**
   * Revoke all refresh tokens for a user (logout)
   */
  @Transactional
  public void revokeAllUserTokens(Integer userId) {
    refreshTokenRepository.revokeAllUserTokens(userId);
  }

  /**
   * Clean up expired refresh tokens (can be called periodically)
   */
  @Transactional
  public void cleanupExpiredTokens() {
    refreshTokenRepository.deleteExpiredTokens(LocalDateTime.now());
  }

  /**
   * Get all non-revoked refresh tokens for a user
   */
  public java.util.List<RefreshToken> getUserRefreshTokens(Integer userId) {
    return refreshTokenRepository.findByUserIdAndIsRevokedFalse(userId);
  }
}

