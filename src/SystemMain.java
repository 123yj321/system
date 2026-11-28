import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * 系统主启动类（V1.4 自定义异常）
 * 增量改造（基于 V1.3）：新增自定义异常体系，登录/注册/数据校验失败处主动抛出业务异常，
 * 程序入口统一捕获 BusinessException，仅输出中文友好提示，屏蔽底层堆栈（开闭原则：
 * 后续新增错误场景只需新增异常类，无需修改入口捕获逻辑）。
 * 本阶段仍为单类实现，异常类独立，业务逻辑保留
 */
public class SystemMain {

    // 内存存储全部用户对象
    private static List<User> userList = new ArrayList<>();

    public static void main(String[] args) {
        // 程序启动：自动加载用户数据；首次运行无文件则初始化内置账号并落盘
        userList = FileUtil.loadUsers();
        if (userList.isEmpty()) {
            userList.add(new User("admin", "123456", "admin", LocalDateTime.now()));
            userList.add(new User("student", "123456", "student", LocalDateTime.now()));
            FileUtil.saveUsers(userList);
        }

        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.println("===== 欢迎使用系统 =====");
            System.out.println("1. 登录");
            System.out.println("2. 注册");
            System.out.println("0. 退出");
            System.out.print("请选择：");
            String choice = scanner.nextLine();

            try {
                switch (choice) {
                    case "1":
                        login(scanner);
                        break;
                    case "2":
                        register(scanner);
                        break;
                    case "0":
                        System.out.println("已退出系统，再见！");
                        scanner.close();
                        return;
                    default:
                        System.out.println("无效选项，请重新选择！");
                }
            } catch (BusinessException e) {
                // 统一捕获业务异常，只输出中文友好提示，屏蔽底层堆栈信息
                System.out.println(e.getMessage());
            }
        }
    }

    // 登录
    private static void login(Scanner scanner) {
        System.out.print("请输入账号：");
        String username = scanner.nextLine();
        System.out.print("请输入密码：");
        String password = scanner.nextLine();

        User matched = null;
        for (User u : userList) {
            if (u.getUsername().equals(username)) {
                matched = u;
                break;
            }
        }
        if (matched == null) {
            throw new UserNotFoundException("登录失败：用户不存在！");
        }
        if (!matched.getPassword().equals(password)) {
            throw new PasswordErrorException("登录失败：密码错误！");
        }
        String roleText = "admin".equals(matched.getRole()) ? "管理员" : "学生";
        System.out.println("登录成功！欢迎您，【" + roleText + "】" + matched.getUsername());
    }

    // 注册
    private static void register(Scanner scanner) {
        System.out.print("请输入用户名：");
        String username = scanner.nextLine();
        System.out.print("请输入密码：");
        String password = scanner.nextLine();
        System.out.println("请选择角色：1.管理员  2.学生");
        System.out.print("请选择：");
        String roleChoice = scanner.nextLine();
        String role = "1".equals(roleChoice) ? "admin" : "student";

        // 数据校验：失败主动抛出自定义异常
        validateUsername(username);
        validatePassword(password);

        // 用户名唯一查重（遍历 List）
        for (User u : userList) {
            if (u.getUsername().equals(username)) {
                throw new UserExistsException("注册失败：用户名已存在，禁止重复注册！");
            }
        }

        // 构造对象 -> 写入集合 -> 落盘保存 -> 再展示
        User user = new User(username, password, role, LocalDateTime.now());
        userList.add(user);
        FileUtil.saveUsers(userList);
        System.out.println("注册成功！用户信息如下：");
        System.out.println(user.toString());
    }

    // 账号校验：非空，失败抛出参数异常
    private static void validateUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            throw new ParamEmptyException("注册失败：用户名不能为空！");
        }
    }

    // 密码合法性校验：非空且长度≥6，失败抛出参数异常
    private static void validatePassword(String password) {
        if (password == null || password.isEmpty()) {
            throw new ParamEmptyException("注册失败：密码不能为空！");
        }
        if (password.length() < 6) {
            throw new ParamEmptyException("注册失败：密码长度不能少于6位！");
        }
    }
}
