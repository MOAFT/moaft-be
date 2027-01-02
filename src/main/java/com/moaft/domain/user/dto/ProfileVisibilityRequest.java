package com.moaft.domain.user.dto;

import jakarta.validation.constraints.NotNull;

public record ProfileVisibilityRequest(
        @NotNull Boolean isProfilePublic
) {
}
