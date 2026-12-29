package view;

import common.BusinessException;
import common.Result;
import controller.OperationLogController;
import controller.ReserveController;
import controller.ResourceController;
import controller.UserController;
import entity.CampusResource;
import entity.ReserveRecord;
import entity.User;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Scanner;

/**
 * 主视图（MVC-View 层）：系统入口菜单（登录 / 注册）。
 * 职责：读取控制台输入、打印菜单与提示、接收 Controller 返回的 Result 并展示。
 * 禁止写业务判断 / 文件 IO / 状态机逻辑。
 * 调用链路：MainView → UserController → UserService → UserDao。
 */
public class MainView {

    private final Scanner scanner;
    private final UserController userController;
    private final ResourceController resourceController;
    private final ReserveController reserveController;
    private final OperationLogController operationLogController;
    private User currentUser;

    public MainView() {
        this.scanner = new Scanner(System.in, StandardCharsets.UTF_8);
        this.userController = new UserController();
        this.resourceController = new ResourceController();
        this.reserveController = new ReserveController();
        // 构造时即触发 OperationLogDao 单例加载磁盘历史日志到内存
        this.operationLogController = new OperationLogController();
    }

    public void start() {
        while (true) {
            System.out.println("===== 欢迎使用系统 =====");
            System.out.println("1. 登录");
            System.out.println("2. 注册");
            System.out.println("0. 退出");
            System.out.print("请选择：");
            String choice = scanner.nextLine();

            try {
                switch (choice) {
                    case "1": {
                        System.out.print("请输入账号：");
                        String username = scanner.nextLine();
                        System.out.print("请输入密码：");
                        String password = scanner.nextLine();
                        Result<User> loginResult = userController.login(username, password);
                        System.out.println(loginResult.getMsg());
                        if (loginResult.isSuccess()) {
                            currentUser = loginResult.getData();
                            dispatchRoleMenu();
                        }
                        break;
                    }
                    case "2": {
                        System.out.print("请输入用户名：");
                        String username = scanner.nextLine();
                        System.out.print("请输入密码：");
                        String password = scanner.nextLine();
                        System.out.println("请选择角色：1.管理员  2.学生");
                        System.out.print("请选择：");
                        String roleChoice = scanner.nextLine();
                        String role = "1".equals(roleChoice) ? "admin" : "student";
                        Result<User> regResult = userController.register(username, password, role);
                        System.out.println(regResult.getMsg());
                        if (regResult.isSuccess() && regResult.getData() != null) {
                            System.out.println(regResult.getData().toString());
                        }
                        break;
                    }
                    case "0":
                        System.out.println("已退出系统，再见！");
                        scanner.close();
                        return;
                    default:
                        System.out.println("无效选项，请重新选择！");
                }
            } catch (BusinessException e) {
                System.out.println(e.getMessage());
            }
        }
    }

    /** 登录成功后按角色分发到对应子视图 */
    private void dispatchRoleMenu() {
        boolean isAdmin = "admin".equals(currentUser.getRole());
        if (isAdmin) {
            new AdminView(scanner, currentUser, resourceController, reserveController, operationLogController).show();
        } else {
            new StudentView(scanner, currentUser, resourceController, reserveController).show();
        }
        currentUser = null;
    }

    // ===== View 层共享打印辅助（纯展示，不含业务逻辑）=====

    public static void printResourceList(List<CampusResource> list, boolean showStatus) {
        if (list == null || list.isEmpty()) {
            return;
        }
        for (CampusResource res : list) {
            if (showStatus) {
                System.out.println("ID=" + res.getId() + " | 名称=" + res.getName() + " | 类型=" + res.getType()
                        + " | 状态=" + res.getStatus() + " | 位置=" + res.getLocation());
            } else {
                System.out.println("ID=" + res.getId() + " | 名称=" + res.getName() + " | 类型=" + res.getType()
                        + " | 位置=" + res.getLocation());
            }
        }
    }

    public static void printReserveList(List<ReserveRecord> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        for (ReserveRecord r : list) {
            System.out.println(r.toString());
        }
    }
}
