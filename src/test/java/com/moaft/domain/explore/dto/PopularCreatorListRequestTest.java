package com.moaft.domain.explore.dto;

import jakarta.validation.Validation;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class PopularCreatorListRequestTest {

    @ParameterizedTest
    @CsvSource({",,0,10", "2,,2,10", ",100,0,100", "0,1,0,1"})
    void defaultsOnlyMissingParameters(Integer page, Integer size, int expectedPage, int expectedSize) {
        var request = new PopularCreatorListRequest(page, size);

        assertThat(request.page()).isEqualTo(expectedPage);
        assertThat(request.size()).isEqualTo(expectedSize);
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            assertThat(factory.getValidator().validate(request)).isEmpty();
        }
    }

    @ParameterizedTest
    @CsvSource({"-1,10,page", "0,0,size", "0,101,size"})
    void rejectsOutOfRangeParameters(int page, int size, String field) {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var violations = factory.getValidator().validate(new PopularCreatorListRequest(page, size));
            assertThat(violations).extracting(v -> v.getPropertyPath().toString()).containsExactly(field);
        }
    }
}
