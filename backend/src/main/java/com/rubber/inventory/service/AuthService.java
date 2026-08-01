package com.rubber.inventory.service;

import com.rubber.inventory.dto.LoginDTO;
import com.rubber.inventory.dto.PasswordDTO;
import com.rubber.inventory.vo.LoginVO;
import com.rubber.inventory.vo.UserVO;

/**
 * 认证Service接口
 */
public interface AuthService {

    /**
     * 用户登录
     */
    LoginVO login(LoginDTO loginDTO);

    /**
     * 获取当前用户信息
     */
    UserVO getCurrentUser();

    /**
     * 修改密码
     */
    void changePassword(PasswordDTO passwordDTO);

    /**
     * 登出
     */
    void logout();
}
