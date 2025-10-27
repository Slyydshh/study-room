package com.ik.exam.service.impl;

import com.ik.exam.entity.User;
import com.ik.exam.mapper.UserMapper;
import com.ik.exam.service.UserService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import org.springframework.stereotype.Service;

/**
 * 用户Service实现类
 * 实现用户相关的业务逻辑
 */
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {
    @Override
    public boolean isAdmin(Long userId) {
        User user = this.getById(userId);
        return user != null && "admin".equals(user.getRole());
    }
} 