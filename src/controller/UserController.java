package controller;

import common.LogAspect;
import common.Result;
import entity.User;
import service.UserService;
import service.UserServiceImpl;

/**
 * 用户控制器（MVC-Controller 层）
 * 接收 View 传入的参数，统一经 LogAspect.invoke 调用 Service 单例（被 @OperationLog 标记的方法自动记日志），
 * 将 Result 回传给 View。不写复杂业务逻辑，不直接操作 Dao。
 */
public class UserController {

    private final UserService userService = UserServiceImpl.getInstance();

    public void initDefaultData() {
        LogAspect.invoke(userService, "initDefaultData", new Object[]{}, null);
    }

    public Result<User> login(String username, String password) {
        // 登录时尚未登录，currentUser 传 null；切面会从返回结果解析操作人
        return LogAspect.invoke(userService, "login", new Object[]{username, password}, null);
    }

    public Result<User> register(String username, String password, String role) {
        return LogAspect.invoke(userService, "register", new Object[]{username, password, role}, null);
    }
}
