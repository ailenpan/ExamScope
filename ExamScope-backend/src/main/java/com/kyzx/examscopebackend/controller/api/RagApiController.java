package com.kyzx.examscopebackend.controller.api;

import com.kyzx.examscopebackend.common.ApiResponse;
import com.kyzx.examscopebackend.common.Maps;
import com.kyzx.examscopebackend.service.RagAnswerService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/rag")
public class RagApiController {
    private final RagAnswerService ragAnswerService;

    public RagApiController(RagAnswerService ragAnswerService) {
        this.ragAnswerService = ragAnswerService;
    }

    @PostMapping("/ask")
    public ApiResponse<Map<String, Object>> ask(@RequestBody Map<String, Object> request) {
        String question = String.valueOf(request.getOrDefault("question", ""));
        if (question.isBlank()) {
            return ApiResponse.ok(Maps.of(
                    "answer", "请输入具体的院校、专业或考情问题。",
                    "sources", java.util.List.of(),
                    "matchedSchool", Maps.of(),
                    "matchedMajor", Maps.of(),
                    "fallback", true,
                    "fallbackReason", "空问题"
            ));
        }
        return ApiResponse.ok(ragAnswerService.answer(question));
    }
}
