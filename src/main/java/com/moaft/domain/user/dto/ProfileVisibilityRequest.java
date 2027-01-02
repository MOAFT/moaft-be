package com.moaft.domain.user.dto;

import jakarta.validation.constraints.NotNull;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.annotation.JsonDeserialize;

public record ProfileVisibilityRequest(
        @NotNull
        @JsonDeserialize(using = StrictBooleanDeserializer.class)
        Boolean isProfilePublic
) {
    public static final class StrictBooleanDeserializer extends ValueDeserializer<Boolean> {
        @Override
        public Boolean deserialize(JsonParser parser, DeserializationContext context) {
            return switch (parser.currentToken()) {
                case VALUE_TRUE -> true;
                case VALUE_FALSE -> false;
                default -> context.reportInputMismatch(Boolean.class, "is_profile_public must be a JSON boolean");
            };
        }
    }
}
