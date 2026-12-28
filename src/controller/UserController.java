package controller;

import common.Result;
import entity.User;
import service.UserService;
import service.UserServiceImpl;

/**
 * 用户控制器（MVC-Controller 层）
 * 接收 View 传入的参数，调用 Service 单例，将 Result 回传给 View。
 * 不写复杂业务逻辑，不直接操作 Dao（迪米特法则：View 不直连 Service）。
 */
public class UserController {

    private final UserService userService = UserServiceImpl.getInstance();

    public void initDefaultData() {
        userService.initDefaultData();
    }

    public Result<User> login(String username, String password) {
        return userService.login(username, password);
    }

    public Result<User> register(String username, String password, String role) {
        return userService.register(username, password, role);
    }
}
