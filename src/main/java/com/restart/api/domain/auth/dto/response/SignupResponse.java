package com.restart.api.domain.auth.dto.response;

import com.restart.api.domain.user.entity.User;

public record SignupResponse(Long userId, String email) {

  public static SignupResponse from(User user) {
    return new SignupResponse(user.getId(), user.getEmail());
  }
}
