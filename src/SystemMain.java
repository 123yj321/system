import java.util.Scanner;

/**
 * 系统主启动类（V1.0 项目初始化）
 * 本阶段所有逻辑均写在主类中，故意耦合，不做分层，为后续迭代重构预留空间。
 */
public class SystemMain {

    // 内置固定测试账号
    private static final String ADMIN_USERNAME = "admin";
    private static final String ADMIN_PASSWORD = "123456";
    private static final String STUDENT_USERNAME = "student";
    private static final String STUDENT_PASSWORD = "123456";

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("===== 欢迎使用系统 =====");
        System.out.print("请输入账号：");
        String username = scanner.nextLine();
        System.out.print("请输入密码：");
        String password = scanner.nextLine();

        // 校验账号密码，区分身份
        if (ADMIN_USERNAME.equals(username) && ADMIN_PASSWORD.equals(password)) {
            System.out.println("登录成功！欢迎您，管理员【" + username + "】");
        } else if (STUDENT_USERNAME.equals(username) && STUDENT_PASSWORD.equals(password)) {
            System.out.println("登录成功！欢迎您，学生【" + username + "】");
        } else {
            System.out.println("登录失败：账号或密码错误！");
        }

        scanner.close();
    }
}
