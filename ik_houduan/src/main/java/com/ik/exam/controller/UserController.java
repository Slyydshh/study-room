package com.ik.exam.controller;


import com.aliyuncs.utils.StringUtils;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ik.exam.common.Result;
import com.ik.exam.entity.User;
import com.ik.exam.service.UserService;
import com.ik.exam.utils.JwtUtil;
import com.ik.exam.vo.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;


/**
 * 用户控制器 - 处理用户认证和权限管理相关的HTTP请求
 * 包括用户登录、权限验证等功能
 */
@Slf4j
@RestController  // REST控制器，返回JSON数据
@RequestMapping("/api/user")  // 用户API路径前缀
@CrossOrigin(origins = "*")  // 允许跨域访问
@Tag(name = "用户管理", description = "用户相关操作，包括登录认证、权限验证等功能")  // Swagger API分组
public class UserController {


    @Autowired
    private UserService userService;

    /**
     * 用户登录
     * @param loginRequestVo 登录请求
     * @return 登录结果
     */
    @PostMapping("/login")  // 处理POST请求
    @Operation(summary = "用户登录", description = "用户通过用户名和密码进行登录验证，返回用户信息和token")  // API描述
    public Result<LoginResponseVo> login(@RequestBody LoginRequestVo loginRequestVo) {

        // 1. 参数校验
        if (loginRequestVo == null ||
                StringUtils.isEmpty(loginRequestVo.getUsername()) ||
                StringUtils.isEmpty(loginRequestVo.getPassword())) {
            return Result.error("用户名或密码不能为空");
        }

        // 2. 查询用户
        User user = userService.getOne(
                new QueryWrapper<User>().eq("username", loginRequestVo.getUsername())
        );

        // 3. 验证用户是否存在
        if (user == null) {
            return Result.error("用户不存在");
        }

        // 4. 验证密码
        if (!loginRequestVo.getPassword().equals(user.getPassword())) {
            return Result.error("密码错误");
        }
        // 5. 状态校验
        if (!"active".equals(user.getStatus())) {
            // 添加日志记录
            log.warn("Account disabled message: 账号已被封禁，请联系管理员");
            return Result.error("账号已被封禁，请联系管理员");
        }

        // 6. 生成token
        String token = JwtUtil.generateToken(Math.toIntExact(user.getId()),user.getUsername());

        // 7. 构造返回结果
        LoginResponseVo responseVo = new LoginResponseVo();
        responseVo.setUserId(user.getId());
        responseVo.setUsername(user.getUsername());
        responseVo.setRealName(user.getRealName());
        responseVo.setRole(user.getRole());
        responseVo.setToken(token);

        log.info("用户{}登录成功！", user.getUsername());
        return Result.success(responseVo);
    }

    /**
     * 用户注册
     * @param registerRequestVo 注册请求
     * @return 注册结果
     */
    @PostMapping("/register")
    @Operation(summary = "用户注册", description = "用户注册，返回用户信息")
    public Result<RegisterResponseVo> register(@RequestBody RegisterRequestVo registerRequestVo) {
        // 参数校验
        if (registerRequestVo == null ||
                StringUtils.isEmpty(registerRequestVo.getUsername()) ||
                StringUtils.isEmpty(registerRequestVo.getPassword()) ||
                StringUtils.isEmpty(registerRequestVo.getRealName())) {
            return Result.error("用户名、密码、真实姓名不能为空");
        }

        // 角色校验
        if (!"teacher".equals(registerRequestVo.getRole()) && !"student".equals(registerRequestVo.getRole())) {
            return Result.error("角色只能选择 teacher 或 student");
        }


        // 检查用户名是否已存在
        if (userService.getOne(new QueryWrapper<User>().eq("username", registerRequestVo.getUsername())) != null) {
            return Result.error("用户名已存在");
        }

        // 创建用户对象
        User user = new User();
        user.setUsername(registerRequestVo.getUsername());
        user.setPassword(registerRequestVo.getPassword());
        user.setRealName(registerRequestVo.getRealName());
        user.setRole(registerRequestVo.getRole());

        // 保存用户
        boolean saveResult = userService.save(user);
        if (!saveResult) {
            return Result.error("注册失败");
        }

        // 构造返回结果
        RegisterResponseVo responseVo = new RegisterResponseVo();
        responseVo.setUserId(user.getId());
        responseVo.setUsername(user.getUsername());
        responseVo.setRealName(user.getRealName());
        responseVo.setRole(user.getRole());

        return Result.success(responseVo);
    }

    /**
     * 检查用户权限
     * @param userId 用户ID
     * @return 权限检查结果
     */
    @GetMapping("/check-admin/{userId}")  // 处理GET请求
    @Operation(summary = "检查管理员权限", description = "验证指定用户是否具有管理员权限")  // API描述
    public Result<Boolean> checkAdmin(
            @Parameter(description = "用户ID") @PathVariable Long userId) {
        boolean isAdmin = userService.isAdmin(userId);
        return Result.success(isAdmin);
    }

    /**
     * 更新用户信息
     * @param userId 用户ID
     * @param updateUserRequestVo 更新参数
     * @return 更新结果
     */

    @PutMapping("/update-user/{userId}")
    @Operation(summary = "更新用户信息", description = "批量更新用户的角色、状态等信息")
    public Result<Boolean> updateUser(
            @Parameter(description = "用户ID") @PathVariable Long userId,
            @Parameter(description = "更新参数") @RequestBody UpdateUserRequestVo updateUserRequestVo) {

        // 检查用户是否存在
        User user = userService.getById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }

        // 更新角色
        if (updateUserRequestVo.getRole() != null) {
            if (!"teacher".equals(updateUserRequestVo.getRole()) &&
                    !"student".equals(updateUserRequestVo.getRole()) &&
                    !"admin".equals(updateUserRequestVo.getRole())) {
                return Result.error("角色只能选择 teacher、student 或 admin");
            }
            user.setRole(updateUserRequestVo.getRole());
        }

        // 更新状态
        if (updateUserRequestVo.getStatus() != null) {
            if (!"active".equals(updateUserRequestVo.getStatus()) &&
                    !"inactive".equals(updateUserRequestVo.getStatus())) {
                return Result.error("状态只能选择 active 或 inactive");
            }
            user.setStatus(updateUserRequestVo.getStatus());
        }


        // 执行更新
        boolean updateResult = userService.updateById(user);
        return Result.success(updateResult);
    }

    /**
     * 删除用户
     * @param userId 用户ID
     * @return 删除结果
     */
    @DeleteMapping("/delete-user/{userId}")
    @Operation(summary = "删除用户", description = "管理员逻辑删除指定用户")
    public Result<Boolean> deleteUser(
            @Parameter(description = "用户ID") @PathVariable Long userId) {
        // 检查用户是否存在
        User user = userService.getById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }


        // 逻辑删除用户
        boolean deleteResult = userService.removeById(userId);
        return Result.success(deleteResult);
    }
    /**
     * 查询所有用户列表
     * @param page 页码，默认1
     * @param size 每页大小，默认10
     * @return 用户列表分页数据
     */
    @GetMapping("/list")
    @Operation(summary = "查询所有用户", description = "分页获取所有用户的详细信息，不分角色")
    public Result<IPage<User>> getAllUsers(
            @Parameter(description = "页码，默认1") @RequestParam(defaultValue = "1") Integer page,
            @Parameter(description = "每页大小，默认10") @RequestParam(defaultValue = "10") Integer size) {

        Page<User> pageObj = new Page<>(page, size);
        IPage<User> result = userService.getAllUsers(pageObj);

        return Result.success(result);
    }
}
