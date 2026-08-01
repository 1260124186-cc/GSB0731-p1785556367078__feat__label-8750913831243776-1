package com.rubber.inventory.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rubber.inventory.common.Constants;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.ResultCode;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.dto.UserDTO;
import com.rubber.inventory.entity.Role;
import com.rubber.inventory.entity.User;
import com.rubber.inventory.entity.UserRole;
import com.rubber.inventory.exception.BusinessException;
import com.rubber.inventory.mapper.RoleMapper;
import com.rubber.inventory.mapper.UserMapper;
import com.rubber.inventory.mapper.UserRoleMapper;
import com.rubber.inventory.service.UserService;
import com.rubber.inventory.vo.RoleVO;
import com.rubber.inventory.vo.UserVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 用户Service实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private final UserRoleMapper userRoleMapper;
    private final RoleMapper roleMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public PageResult<UserVO> page(QueryDTO queryDTO) {
        Page<User> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());

        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.like(User::getUsername, queryDTO.getKeyword())
                    .or()
                    .like(User::getRealName, queryDTO.getKeyword())
                    .or()
                    .like(User::getPhone, queryDTO.getKeyword());
        }
        if (queryDTO.getStatus() != null) {
            wrapper.eq(User::getStatus, queryDTO.getStatus());
        }
        wrapper.eq(User::getDeleted, 0)
                .orderByDesc(User::getCreateTime);

        Page<User> result = this.page(page, wrapper);

        List<UserVO> voList = result.getRecords().stream().map(user -> {
            UserVO vo = new UserVO();
            BeanUtils.copyProperties(user, vo);

            // 获取角色
            List<Long> roleIds = userRoleMapper.selectRoleIdsByUserId(user.getId());
            if (!roleIds.isEmpty()) {
                List<Role> roles = roleMapper.selectList(
                        new LambdaQueryWrapper<Role>().in(Role::getId, roleIds)
                );
                List<RoleVO> roleVOs = roles.stream().map(role -> {
                    RoleVO roleVO = new RoleVO();
                    BeanUtils.copyProperties(role, roleVO);
                    return roleVO;
                }).collect(Collectors.toList());
                vo.setRoles(roleVOs);
            } else {
                vo.setRoles(Collections.emptyList());
            }

            return vo;
        }).collect(Collectors.toList());

        return new PageResult<>(result.getCurrent(), result.getSize(), result.getTotal(), voList);
    }

    @Override
    public UserVO getDetail(Long id) {
        User user = this.getById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "用户不存在");
        }

        UserVO vo = new UserVO();
        BeanUtils.copyProperties(user, vo);

        // 获取角色
        List<Long> roleIds = userRoleMapper.selectRoleIdsByUserId(id);
        if (!roleIds.isEmpty()) {
            List<Role> roles = roleMapper.selectList(
                    new LambdaQueryWrapper<Role>().in(Role::getId, roleIds)
            );
            List<RoleVO> roleVOs = roles.stream().map(role -> {
                RoleVO roleVO = new RoleVO();
                BeanUtils.copyProperties(role, roleVO);
                return roleVO;
            }).collect(Collectors.toList());
            vo.setRoles(roleVOs);
        }

        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void create(UserDTO userDTO) {
        // 检查用户名是否存在
        long count = this.count(
                new LambdaQueryWrapper<User>()
                        .eq(User::getUsername, userDTO.getUsername())
                        .eq(User::getDeleted, 0)
        );
        if (count > 0) {
            throw new BusinessException(ResultCode.DATA_ALREADY_EXISTS, "用户名已存在");
        }

        User user = new User();
        BeanUtils.copyProperties(userDTO, user);

        // 设置默认密码
        String password = StringUtils.hasText(userDTO.getPassword())
                ? userDTO.getPassword()
                : Constants.DEFAULT_PASSWORD;
        user.setPassword(passwordEncoder.encode(password));

        if (user.getStatus() == null) {
            user.setStatus(Constants.STATUS_NORMAL);
        }

        this.save(user);

        // 保存用户角色关联
        saveUserRoles(user.getId(), userDTO.getRoleIds());

        log.info("新增用户: {}", user.getUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(UserDTO userDTO) {
        User user = this.getById(userDTO.getId());
        if (user == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "用户不存在");
        }

        // 检查用户名是否重复
        long count = this.count(
                new LambdaQueryWrapper<User>()
                        .eq(User::getUsername, userDTO.getUsername())
                        .ne(User::getId, userDTO.getId())
                        .eq(User::getDeleted, 0)
        );
        if (count > 0) {
            throw new BusinessException(ResultCode.DATA_ALREADY_EXISTS, "用户名已存在");
        }

        BeanUtils.copyProperties(userDTO, user);
        // 不更新密码
        user.setPassword(null);

        this.updateById(user);

        // 更新用户角色关联
        userRoleMapper.delete(
                new LambdaQueryWrapper<UserRole>().eq(UserRole::getUserId, user.getId())
        );
        saveUserRoles(user.getId(), userDTO.getRoleIds());

        log.info("修改用户: {}", user.getUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        User user = this.getById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "用户不存在");
        }

        this.removeById(id);

        // 删除用户角色关联
        userRoleMapper.delete(
                new LambdaQueryWrapper<UserRole>().eq(UserRole::getUserId, id)
        );

        log.info("删除用户: {}", user.getUsername());
    }

    @Override
    public void updateStatus(Long id, Integer status) {
        User user = this.getById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "用户不存在");
        }

        user.setStatus(status);
        this.updateById(user);

        log.info("修改用户状态: {} -> {}", user.getUsername(), status);
    }

    private void saveUserRoles(Long userId, List<Long> roleIds) {
        if (!CollectionUtils.isEmpty(roleIds)) {
            List<UserRole> userRoles = new ArrayList<>();
            for (Long roleId : roleIds) {
                UserRole userRole = new UserRole();
                userRole.setUserId(userId);
                userRole.setRoleId(roleId);
                userRoles.add(userRole);
            }
            for (UserRole userRole : userRoles) {
                userRoleMapper.insert(userRole);
            }
        }
    }
}
