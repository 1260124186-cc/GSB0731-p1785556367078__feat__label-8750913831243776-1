package com.rubber.inventory.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.dto.UserDTO;
import com.rubber.inventory.entity.User;
import com.rubber.inventory.vo.UserVO;

import java.util.List;

/**
 * 用户Service接口
 */
public interface UserService extends IService<User> {

    /**
     * 分页查询用户
     */
    PageResult<UserVO> page(QueryDTO queryDTO);

    /**
     * 获取用户详情
     */
    UserVO getDetail(Long id);

    /**
     * 新增用户
     */
    void create(UserDTO userDTO);

    /**
     * 修改用户
     */
    void update(UserDTO userDTO);

    /**
     * 删除用户
     */
    void delete(Long id);

    /**
     * 修改用户状态
     */
    void updateStatus(Long id, Integer status);
}
