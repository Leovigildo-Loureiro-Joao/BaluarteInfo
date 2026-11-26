package com.igreja.api.dto.config;

import tools.jackson.databind.JsonNode;
import com.igreja.api.enums.ConfigType;

import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.NotNull;

public record ConfiguracaoDto(@NotNull JsonNode value, @Enumerated(EnumType.STRING) ConfigType type) {
    
}
