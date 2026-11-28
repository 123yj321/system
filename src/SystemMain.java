import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * 系统主启动类（V1.2 面向对象封装：User 实体类重构）
 * 增量改造（基于 V1.1）：HashMap<String,String> 升级为 List<User>，
 * 注册时保存角色与注册时间，实体仅承载数据。本阶段仍为单类实现，
 * 仅做数据模型升级，为后续分层迭代铺垫。
 */
public class SystemMain {

    // 内存存储全部用户对象（V1.2：由 Map 升级为 List<User>）
    private static final List<User> userList = new ArrayList<>();

    // 内置固定测试账号（V1.0 基线，随实体化恢复并补全角色/注册时间）
    static {
        userList.add(new User("admin", "123456", "admin", LocalDateTime.now()));
        userList.add(new User("student", "123456", "student", LocalDateTime.now()));
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.println("===== 欢迎使用系统 =====");
            System.out.println("1. 登录");
            System.out.println("2. 注册");
            System.out.println("0. 退出");
            System.out.print("请选择：");
            String choice = scanner.nextLine();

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
            if (u.getUsername().equals(username) && u.getPassword().equals(password)) {
                matched = u;
                break;
            }
        }
        if (matched != null) {
            String roleText = "admin".equals(matched.getRole()) ? "管理员" : "学生";
            System.out.println("登录成功！欢迎您，【" + roleText + "】" + matched.getUsername());
        } else {
            System.out.println("登录失败：账号或密码错误！");
        }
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

        // 账号校验
        String usernameMsg = validateUsername(username);
        if (usernameMsg != null) {
            System.out.println("注册失败：" + usernameMsg);
            return;
        }
        // 密码合法性校验
        String passwordMsg = validatePassword(password);
        if (passwordMsg != null) {
            System.out.println("注册失败：" + passwordMsg);
            return;
        }
        // 用户名唯一查重（遍历 List）
        for (User u : userList) {
            if (u.getUsername().equals(username)) {
                System.out.println("注册失败：用户名已存在，禁止重复注册！");
                return;
            }
        }

        // 构造对象 -> 写入集合 -> 再展示
        User user = new User(username, password, role, LocalDateTime.now());
        userList.add(user);
        System.out.println("注册成功！用户信息如下：");
        System.out.println(user.toString());
    }

    // 账号校验：非空
    private static String validateUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            return "用户名不能为空！";
        }
        return null;
    }

    // 密码合法性校验：非空且长度≥6
    private static String validatePassword(String password) {
        if (password == null || password.isEmpty()) {
            return "密码不能为空！";
        }
        if (password.length() < 6) {
            return "密码长度不能少于6位！";
        }
        return null;
    }
}
