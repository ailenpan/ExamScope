package com.kyzx.examscopebackend.controller;

import com.kyzx.examscopebackend.common.ApiResponse;
import com.kyzx.examscopebackend.common.Maps;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class RootController {
    @GetMapping("/")
    public ApiResponse<Map<String, Object>> index() {
        return ApiResponse.ok(Maps.of(
                "name", "ExamScope-backend",
                "status", "running",
                "port", 8080,
                "apis", Maps.of(
                        "home", "/api/home/config",
                        "schools", "/api/schools",
                        "adminLogin", "/api/admin/auth/login"
                )
        ));
    }
}
