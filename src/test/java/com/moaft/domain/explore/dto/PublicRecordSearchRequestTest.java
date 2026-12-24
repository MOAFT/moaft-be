package com.moaft.domain.explore.dto;

import com.moaft.domain.record.entity.ResultType;
import jakarta.validation.Valid;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PublicRecordSearchRequestTest {
    private final BindingController controller = new BindingController();
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(controller).build();

    @Test
    void appliesDefaults() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
        assertThat(controller.request).isEqualTo(new PublicRecordSearchRequest(
                null, List.of(), List.of(), RecordSortType.LATEST, 0, 12));
    }

    @Test
    void bindsMultipleFilters() throws Exception {
        mvc.perform(get("/").param("keyword", "캐릭터")
                        .param("result_types", "IMAGE,VIDEO").param("category_ids", "1,2")
                        .param("sort", "MOST_SAVED").param("page", "2").param("size", "5"))
                .andExpect(status().isOk());
        assertThat(controller.request).isEqualTo(new PublicRecordSearchRequest(
                "캐릭터", List.of(ResultType.IMAGE, ResultType.VIDEO), List.of(1L, 2L),
                RecordSortType.MOST_SAVED, 2, 5));
    }

    @ParameterizedTest
    @ValueSource(strings = {"page=-1", "size=0", "category_ids=0", "result_types=INVALID", "sort=INVALID"})
    void rejectsInvalidParameters(String query) throws Exception {
        mvc.perform(get("/?" + query)).andExpect(status().isBadRequest());
    }

    @RestController
    static class BindingController {
        private PublicRecordSearchRequest request;

        @GetMapping("/")
        void bind(@Valid @ModelAttribute PublicRecordSearchRequest request) {
            this.request = request;
        }
    }
}
