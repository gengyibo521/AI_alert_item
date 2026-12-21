package com.gengyibo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.gengyibo.dao.dto.ChangePasswordDTO;
import com.gengyibo.dao.dto.LoginDTO;
import com.gengyibo.dao.dto.UpdateUserDTO;
import com.gengyibo.dao.entity.User;
import com.gengyibo.dao.vo.LoginVO;
import com.gengyibo.mapper.UserMapper;
import com.gengyibo.service.RedisCacheService;
import com.gengyibo.service.system.UserService;
import com.gengyibo.utils.JwtUtil;
import com.gengyibo.utils.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private final RedisCacheService redisCacheService;
    
    // 缓存键前缀
    private static final String USER_CACHE_KEY = "user:id:";
    private static final String USERNAME_CACHE_KEY = "user:username:";
    private static final String USER_LIST_CACHE_KEY = "user:list:";
    private static final long USER_CACHE_TTL = 15L; // 15分钟

    @Override
    public LoginVO login(LoginDTO loginDTO) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, loginDTO.getUsername());
        User user = this.getOne(wrapper);

        if (user == null) {
            throw new RuntimeException("用户名或密码错误");
        }

        if (!user.getPassword().equals(loginDTO.getPassword())) {
            throw new RuntimeException("用户名或密码错误");
        }

        if (user.getStatus() == 0) {
            throw new RuntimeException("账号已被禁用");
        }

        String token = JwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());

        LoginVO loginVO = new LoginVO();
        loginVO.setUserId(user.getId());
        loginVO.setUsername(user.getUsername());
        loginVO.setRealName(user.getRealName());
        loginVO.setRole(user.getRole());
        loginVO.setToken(token);
        
        // 登录成功后清除用户缓存，确保下次查询获取最新数据
        redisCacheService.delete(USER_CACHE_KEY + user.getId());
        redisCacheService.delete(USERNAME_CACHE_KEY + user.getUsername());

        return loginVO;
    }

    @Override
    public void updateUser(UpdateUserDTO updateUserDTO) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new RuntimeException("用户未登录");
        }

        User user = this.getById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        // 更新用户信息
        if (updateUserDTO.getRealName() != null) {
            user.setRealName(updateUserDTO.getRealName());
        }
        if (updateUserDTO.getPhone() != null) {
            user.setPhone(updateUserDTO.getPhone());
        }

        this.updateById(user);
        
        // 更新后清除缓存
        redisCacheService.delete(USER_CACHE_KEY + userId);
        redisCacheService.delete(USERNAME_CACHE_KEY + user.getUsername());
        log.info("用户信息已更新并清除缓存，userId: {}", userId);
    }

    @Override
    public void changePassword(ChangePasswordDTO changePasswordDTO) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new RuntimeException("用户未登录");
        }

        User user = this.getById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        // 验证旧密码
        if (!user.getPassword().equals(changePasswordDTO.getOldPassword())) {
            throw new RuntimeException("旧密码错误");
        }

        // 验证新密码长度
        if (changePasswordDTO.getNewPassword() == null || changePasswordDTO.getNewPassword().length() < 6) {
            throw new RuntimeException("新密码长度不能少于6位");
        }

        // 更新密码
        user.setPassword(changePasswordDTO.getNewPassword());
        this.updateById(user);
        
        // 密码变更后清除缓存
        redisCacheService.delete(USER_CACHE_KEY + userId);
        redisCacheService.delete(USERNAME_CACHE_KEY + user.getUsername());
        log.info("用户密码已变更并清除缓存，userId: {}", userId);
    }
    
    @Override
    public Map<String, Object> getUserList(int pageNum, int pageSize, String role, Integer status) {
        log.info("查询用户列表，页码: {}, 每页: {}, 角色: {}, 状态: {}", pageNum, pageSize, role, status);
        
        // 构建缓存键
        String cacheKey = buildUserListCacheKey(pageNum, pageSize, role, status);
        
        // 尝试从缓存获取
        Map<String, Object> cachedResult = (Map<String, Object>) redisCacheService.get(cacheKey);
        if (cachedResult != null) {
            log.debug("从缓存获取用户列表");
            return cachedResult;
        }
        
        // 从数据库查询
        Page<User> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        
        // 排除admin角色（管理员不在此列表显示）
        wrapper.ne(User::getRole, "admin");
        
        // 角色筛选
        if (role != null && !role.isEmpty()) {
            wrapper.eq(User::getRole, role);
        }
        
        // 状态筛选
        if (status != null) {
            wrapper.eq(User::getStatus, status);
        }
        
        // 按创建时间倒序
        wrapper.orderByDesc(User::getCreateTime);
        
        Page<User> resultPage = this.page(page, wrapper);
        
        Map<String, Object> response = new HashMap<>();
        response.put("total", resultPage.getTotal());
        response.put("pageNum", resultPage.getCurrent());
        response.put("pageSize", resultPage.getSize());
        response.put("records", resultPage.getRecords());
        
        log.info("查询成功，共 {} 条记录", resultPage.getTotal());
        
        // 将结果放入缓存
        redisCacheService.set(cacheKey, response, USER_CACHE_TTL, TimeUnit.MINUTES);
        log.debug("用户列表已缓存: {}", cacheKey);
        
        return response;
    }
    
    @Override
    public void addUser(User user) {
        log.info("新增用户: {}", user.getUsername());
        this.save(user);
        
        // 清除用户列表缓存
        clearUserListCache();
        
        log.info("用户创建成功: {}", user.getUsername());
    }
    
    @Override
    public void updateUserByAdmin(Long id, User user) {
        log.info("更新用户信息，ID: {}", id);
        
        User existingUser = this.getById(id);
        if (existingUser == null) {
            throw new RuntimeException("用户不存在");
        }
        
        // 更新字段
        if (user.getRealName() != null) {
            existingUser.setRealName(user.getRealName());
        }
        if (user.getPhone() != null) {
            existingUser.setPhone(user.getPhone());
        }
        if (user.getStatus() != null) {
            existingUser.setStatus(user.getStatus());
        }
        
        this.updateById(existingUser);
        
        // 清除缓存
        clearUserListCache();
        redisCacheService.delete(USER_CACHE_KEY + id);
        redisCacheService.delete(USERNAME_CACHE_KEY + existingUser.getUsername());
        
        log.info("用户更新成功: {}", existingUser.getUsername());
    }
    
    @Override
    public void disableUser(Long id) {
        log.info("禁用用户，ID: {}", id);
        
        User user = this.getById(id);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        
        user.setStatus(0); // 设置为禁用
        this.updateById(user);
        
        // 清除缓存
        clearUserListCache();
        redisCacheService.delete(USER_CACHE_KEY + id);
        redisCacheService.delete(USERNAME_CACHE_KEY + user.getUsername());
        
        log.info("用户禁用成功: {}", user.getUsername());
    }
    
    /**
     * 根据ID获取用户（带缓存）
     */
    public User getUserByIdWithCache(Long userId) {
        String cacheKey = USER_CACHE_KEY + userId;
        
        // 尝试从缓存获取
        User cachedUser = (User) redisCacheService.get(cacheKey);
        if (cachedUser != null) {
            log.debug("从缓存获取用户信息: userId={}", userId);
            return cachedUser;
        }
        
        // 从数据库查询
        User user = this.getById(userId);
        
        // 如果找到用户，放入缓存
        if (user != null) {
            redisCacheService.set(cacheKey, user, USER_CACHE_TTL, TimeUnit.MINUTES);
            log.debug("用户信息已缓存: userId={}", userId);
        }
        
        return user;
    }
    
    /**
     * 根据用户名获取用户（带缓存）
     */
    public User getUserByUsernameWithCache(String username) {
        String cacheKey = USERNAME_CACHE_KEY + username;
        
        // 尝试从缓存获取
        User cachedUser = (User) redisCacheService.get(cacheKey);
        if (cachedUser != null) {
            log.debug("从缓存获取用户信息: username={}", username);
            return cachedUser;
        }
        
        // 从数据库查询
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        User user = this.getOne(wrapper);
        
        // 如果找到用户，放入缓存
        if (user != null) {
            redisCacheService.set(cacheKey, user, USER_CACHE_TTL, TimeUnit.MINUTES);
            log.debug("用户信息已缓存: username={}", username);
        }
        
        return user;
    }
    
    /**
     * 构建用户列表缓存键
     */
    private String buildUserListCacheKey(int pageNum, int pageSize, String role, Integer status) {
        StringBuilder keyBuilder = new StringBuilder(USER_LIST_CACHE_KEY);
        keyBuilder.append("page_").append(pageNum)
                  .append("_size_").append(pageSize);
        
        if (role != null && !role.isEmpty()) {
            keyBuilder.append("_role_").append(role);
        }
        if (status != null) {
            keyBuilder.append("_status_").append(status);
        }
        
        return keyBuilder.toString();
    }
    
    /**
     * 清除用户列表缓存
     */
    private void clearUserListCache() {
        String pattern = USER_LIST_CACHE_KEY + "*";
        redisCacheService.deleteByPattern(pattern);
        log.info("已清除所有用户列表缓存，pattern: {}", pattern);
    }
}
