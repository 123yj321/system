import java.util.HashMap;
import java.util.Map;
import java.util.Scanner;

/**
 * 系统主启动类（V1.1 用户注册功能）
 * 增量改造：删除 V1.0 硬编码账号，改用 HashMap 动态存储，新增注册功能与菜单。
 * 本阶段仍为单类实现，仅抽离独立校验方法，落实单一职责（校验与主交互分离）。
 */
public class SystemMain {

    // 内存存储用户账号密码：key=用户名，value=密码
    private static final Map<String, String> userMap = new HashMap<>();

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

        String stored = userMap.get(username);
        if (stored != null && stored.equals(password)) {
            System.out.println("登录成功！欢迎您，【" + username + "】");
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
        // 用户名唯一查重
        if (userMap.containsKey(username)) {
            System.out.println("注册失败：用户名已存在，禁止重复注册！");
            return;
        }

        userMap.put(username, password);
        System.out.println("注册成功！您现在可以使用该账号登录。");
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
