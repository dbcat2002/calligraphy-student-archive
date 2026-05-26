package com.calligraphy.modules.auth.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.calligraphy.common.annotation.OperationLog;
import com.calligraphy.common.result.R;
import com.calligraphy.modules.auth.dto.ChangePasswordDTO;
import com.calligraphy.modules.auth.dto.LoginDTO;
import com.calligraphy.modules.auth.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    @OperationLog(action = "login", target = "auth")
    public R<Map<String, Object>> login(@Valid @RequestBody LoginDTO dto) {
        return R.ok(authService.login(dto));
    }

    @PostMapping("/logout")
    @OperationLog(action = "logout", target = "auth")
    public R<Void> logout() {
        StpUtil.logout();
        return R.ok();
    }

    @GetMapping("/me")
    public R<Map<String, Object>> me() {
        return R.ok(authService.me());
    }

    @PutMapping("/password")
    @OperationLog(action = "change_password", target = "auth")
    public R<Void> changePassword(@Valid @RequestBody ChangePasswordDTO dto) {
        authService.changePassword(dto);
        return R.ok();
    }
}
