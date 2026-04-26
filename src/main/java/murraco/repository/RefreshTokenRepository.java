package murraco.repository;

import murraco.model.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Integer> {

  Optional<RefreshToken> findByToken(String token);

  @Query("SELECT rt FROM RefreshToken rt WHERE rt.user.id = ?1 AND rt.isRevoked = false")
  List<RefreshToken> findByUserIdAndIsRevokedFalse(Integer userId);

  @Query("DELETE FROM RefreshToken rt WHERE rt.expiryDate < ?1")
  void deleteExpiredTokens(LocalDateTime now);

  @Modifying
  @Query("DELETE FROM RefreshToken rt WHERE rt.user.id = ?1 AND rt.isRevoked = false")
  void revokeAllUserTokens(Integer userId);
}

