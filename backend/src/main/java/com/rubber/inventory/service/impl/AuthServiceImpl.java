package com.rubber.inventory.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rubber.inventory.common.ResultCode;
import com.rubber.inventory.dto.LoginDTO;
import com.rubber.inventory.dto.PasswordDTO;
import com.rubber.inventory.entity.Permission;
import com.rubber.inventory.entity.Role;
import com.rubber.inventory.entity.User;
import com.rubber.inventory.exception.BusinessException;
import com.rubber.inventory.mapper.PermissionMapper;
import com.rubber.inventory.mapper.RoleMapper;
import com.rubber.inventory.mapper.UserMapper;
import com.rubber.inventory.mapper.UserRoleMapper;
import com.rubber.inventory.security.JwtTokenProvider;
import com.rubber.inventory.security.SecurityUser;
import com.rubber.inventory.service.AuthService;
import com.rubber.inventory.vo.LoginVO;
import com.rubber.inventory.vo.RoleVO;
import com.rubber.inventory.vo.UserVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 认证Service实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final UserRoleMapper userRoleMapper;
    private final PermissionMapper permissionMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public LoginVO login(LoginDTO loginDTO) {
        log.info("用户登录: {}", loginDTO.getUsername());

        // 认证
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        loginDTO.getUsername(),
                        loginDTO.getPassword()
                )
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);

        // 生成Token
        String token = jwtTokenProvider.generateToken(authentication);

        // 构建响应
        LoginVO loginVO = new LoginVO();
        loginVO.setToken(token);
        loginVO.setExpiresIn(jwtTokenProvider.getExpiration() / 1000);

        // 获取用户信息
        SecurityUser securityUser = (SecurityUser) authentication.getPrincipal();
        UserVO userVO = getUserInfo(securityUser.getId());
        loginVO.setUser(userVO);

        return loginVO;
    }

    @Override
    public UserVO getCurrentUser() {
        SecurityUser securityUser = getCurrentSecurityUser();
        return getUserInfo(securityUser.getId());
    }

    @Override
    public void changePassword(PasswordDTO passwordDTO) {
        SecurityUser securityUser = getCurrentSecurityUser();
        User user = userMapper.selectById(securityUser.getId());

        if (!passwordEncoder.matches(passwordDTO.getOldPassword(), user.getPassword())) {
            throw new BusinessException("原密码错误");
        }

        user.setPassword(passwordEncoder.encode(passwordDTO.getNewPassword()));
        userMapper.updateById(user);

        log.info("用户修改密码成功: {}", user.getUsername());
    }

    @Override
    public void logout() {
        SecurityContextHolder.clearContext();
    }

    private SecurityUser getCurrentSecurityUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof SecurityUser)) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return (SecurityUser) authentication.getPrincipal();
    }

    private UserVO getUserInfo(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "用户不存在");
        }

        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);

        // 获取角色
        List<Long> roleIds = userRoleMapper.selectRoleIdsByUserId(userId);
        if (!roleIds.isEmpty()) {
            List<Role> roles = roleMapper.selectList(
                    new LambdaQueryWrapper<Role>()
                            .in(Role::getId, roleIds)
                            .eq(Role::getDeleted, 0)
            );
            List<RoleVO> roleVOs = roles.stream().map(role -> {
                RoleVO roleVO = new RoleVO();
                BeanUtils.copyProperties(role, roleVO);
                return roleVO;
            }).collect(Collectors.toList());
            userVO.setRoles(roleVOs);

            // 获取权限
            List<Permission> permissions = permissionMapper.selectByRoleIds(roleIds);
            List<String> permissionCodes = permissions.stream()
                    .map(Permission::getPermissionCode)
                    .collect(Collectors.toList());
            userVO.setPermissions(permissionCodes);
        } else {
            userVO.setRoles(Collections.emptyList());
            userVO.setPermissions(Collections.emptyList());
        }

        return userVO;
    }
}
