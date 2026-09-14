package com.interviewroadmap.identity.model.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Objects;

public record RegisterCredentialsRequest(
    @NotBlank @Size(min = 3, max = 40) @Pattern(regexp = "^[A-Za-z0-9][A-Za-z0-9._-]*$")
        String username,
    @NotBlank @Email @Size(max = 320) String email,
    @NotBlank @Size(min = 12, max = 128) String password,
    @NotBlank @Size(min = 12, max = 128) String confirmPassword) {

  @AssertTrue(message = "Passwords must match")
  @JsonIgnore
  @Schema(hidden = true)
  public boolean isPasswordConfirmed() {
    return Objects.equals(password, confirmPassword);
  }
}
