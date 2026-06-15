package com.kyzx.examscopebackend.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.kyzx.examscopebackend.common.ApiResponse;
import com.kyzx.examscopebackend.entity.AdminUser;
import com.kyzx.examscopebackend.security.AdminTokenService;
import com.kyzx.examscopebackend.security.PasswordHasher;
import com.kyzx.examscopebackend.service.CrudServices;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/auth")
public class AdminAuthController {
    private final CrudServices.AdminUserService adminUserService;
    private final PasswordHasher passwordHasher;
    private final AdminTokenService tokenService;

    public AdminAuthController(CrudServices.AdminUserService adminUserService, PasswordHasher passwordHasher, AdminTokenService tokenService) {
        this.adminUserService = adminUserService;
        this.passwordHasher = passwordHasher;
        this.tokenService = tokenService;
    }

    @PostMapping("/login")
    public ApiResponse<Map<String, Object>> login(@RequestBody LoginRequest request) {
        AdminUser user = adminUserService.getOne(new LambdaQueryWrapper<AdminUser>()
                .eq(AdminUser::getUsername, request.username())
                .last("limit 1"));
        if (user == null || !"ACTIVE".equalsIgnoreCase(user.getStatus()) || user.getEnabled() == null || user.getEnabled() == 0) {
            return ApiResponse.fail("账号不存在或已停用");
        }
        if (!passwordHasher.matches(request.password(), user.getPasswordHash())) {
            return ApiResponse.fail("账号或密码错误");
        }
        String token = tokenService.issue(user);
        return ApiResponse.ok(Map.of(
                "token", token,
                "user", Map.of(
                        "id", user.getId(),
                        "username", user.getUsername(),
                        "realName", user.getRealName(),
                        "role", user.getRole()
                )
        ));
    }

    public record LoginRequest(String username, String password) {}
}
