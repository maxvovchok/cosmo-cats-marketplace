package com.cosmocats.marketplace.web.category;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequestDto(@NotBlank @Size(max = 60) String name) {
}
