package murraco.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class RefreshTokenRequest {

  @Schema(description = "The refresh token obtained during authentication", example = "eyJhbGc...")
  @NotBlank(message = "Refresh token cannot be blank")
  private String refreshToken;
}

