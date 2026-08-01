package com.rubber.inventory.controller;

import com.rubber.inventory.annotation.OperationLog;
import com.rubber.inventory.common.Result;
import com.rubber.inventory.dto.LoginDTO;
import com.rubber.inventory.dto.PasswordDTO;
import com.rubber.inventory.service.AuthService;
import com.rubber.inventory.vo.LoginVO;
import com.rubber.inventory.vo.UserVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 认证控制器
 */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * 用户登录
     */
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO loginDTO) {
        return Result.success(authService.login(loginDTO));
    }

    /**
     * 获取当前用户信息
     */
    @GetMapping("/info")
    public Result<UserVO> getCurrentUser() {
        return Result.success(authService.getCurrentUser());
    }

    /**
     * 修改密码
     */
    @PutMapping("/password")
    @OperationLog(module = "系统管理", operation = "修改密码")
    public Result<Void> changePassword(@Valid @RequestBody PasswordDTO passwordDTO) {
        authService.changePassword(passwordDTO);
        return Result.success();
    }

    /**
     * 登出
     */
    @PostMapping("/logout")
    public Result<Void> logout() {
        authService.logout();
        return Result.success();
    }
}
