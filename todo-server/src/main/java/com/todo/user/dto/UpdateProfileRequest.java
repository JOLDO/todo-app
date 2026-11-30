package com.todo.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank(message = "닉네임을 입력하세요.")
        @Size(max = 30, message = "닉네임은 30자 이하입니다.")
        String nickname
) {
}
