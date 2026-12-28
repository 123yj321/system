package service;

import entity.User;
import common.Result;

/**
 * 用户业务接口（业务逻辑层：只做业务校验与流程，返回 Result）
 */
public interface UserService {

    /** 首次运行初始化内置账号 */
    void initDefaultData();

    Result<User> login(String username, String password);

    Result<User> register(String username, String password, String role);
}
