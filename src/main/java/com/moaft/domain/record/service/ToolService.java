package com.moaft.domain.record.service;

import com.moaft.domain.record.dto.ToolResponse;
import com.moaft.domain.record.repository.ToolRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ToolService {

    private final ToolRepository toolRepository;

    @Transactional(readOnly = true)
    public List<ToolResponse> getPresetTools() {
        return toolRepository.findAllByIsPresetTrueOrderByIdAsc().stream()
                .map(ToolResponse::from)
                .toList();
    }
}
