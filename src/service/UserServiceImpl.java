package service;

import common.annotation.OperationLog;
import dao.DaoFactory;
import dao.UserDao;
import entity.User;
import common.BusinessException;
import common.ParamEmptyException;
import common.PasswordErrorException;
import common.Result;
import common.UserExistsException;
import common.UserNotFoundException;

import java.time.LocalDateTime;

/**
 * 用户业务实现：依赖 UserDao 接口（依赖倒置），不直接操作文件。
 */
public class UserServiceImpl implements UserService {

    // 饿汉式单例：全局唯一实例，避免重复创建
    private static final UserService INSTANCE = new UserServiceImpl();

    private final UserDao userDao;

    /** 私有构造，内部经 DaoFactory 装配 DAO 单例（简单工厂 + 依赖倒置） */
    private UserServiceImpl() {
        this.userDao = DaoFactory.getUserDao();
    }

    public static UserService getInstance() {
        return INSTANCE;
    }

    @Override
    public void initDefaultData() {
        if (userDao.findAll().isEmpty()) {
            userDao.add(new User("admin", "123456", "admin", LocalDateTime.now()));
            userDao.add(new User("student", "123456", "student", LocalDateTime.now()));
        }
    }

    @Override
    @OperationLog("用户登录")
    public Result<User> login(String username, String password) {
        try {
            User matched = userDao.findByUsername(username);
            if (matched == null) {
                throw new UserNotFoundException("登录失败：用户不存在！");
            }
            if (!matched.getPassword().equals(password)) {
                throw new PasswordErrorException("登录失败：密码错误！");
            }
            String roleText = "admin".equals(matched.getRole()) ? "管理员" : "学生";
            return Result.success("登录成功！欢迎您，【" + roleText + "】" + matched.getUsername(), matched);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    @Override
    @OperationLog("用户注册")
    public Result<User> register(String username, String password, String role) {
        try {
            validateUsername(username);
            validatePassword(password);
            if (userDao.findByUsername(username) != null) {
                throw new UserExistsException("注册失败：用户名已存在，禁止重复注册！");
            }
            User user = new User(username, password, role, LocalDateTime.now());
            userDao.add(user);
            return Result.success("注册成功！用户信息如下：", user);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    private void validateUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            throw new ParamEmptyException("注册失败：用户名不能为空！");
        }
    }

    private void validatePassword(String password) {
        if (password == null || password.isEmpty()) {
            throw new ParamEmptyException("注册失败：密码不能为空！");
        }
        if (password.length() < 6) {
            throw new ParamEmptyException("注册失败：密码长度不能少于6位！");
        }
    }
}
