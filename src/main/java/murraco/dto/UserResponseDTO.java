package murraco.dto;

import java.time.LocalDateTime;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import murraco.model.AppUserRole;

@Data
public class UserResponseDTO {

  @Schema
  private Integer id;
  @Schema
  private String username;
  @Schema
  private String email;
  @Schema
  private String name;
  @Schema
  private Boolean isActive;
  @Schema
  private LocalDateTime createdAt;
  @Schema
  private LocalDateTime lastLogin;
  @Schema
  List<AppUserRole> appUserRoles;

}
