package ui.console;

import dao.ReserveDao;
import dao.ReserveDaoImpl;
import dao.ResourceDao;
import dao.ResourceDaoImpl;
import dao.UserDao;
import dao.UserDaoImpl;
import entity.CampusResource;
import entity.ReserveRecord;
import entity.User;
import exception.BusinessException;
import exception.ParamEmptyException;
import service.ReserveService;
import service.ReserveServiceImpl;
import service.ResourceService;
import service.ResourceServiceImpl;
import service.UserService;
import service.UserServiceImpl;
import utils.Result;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Scanner;

/**
 * 控制台视图层（V3.1 三层架构重构）
 * 只做交互展示与输入采集，业务逻辑全部委托给 Service 接口，禁止直接访问 DAO / 文件。
 * 层级流向：UI → Service → DAO。
 */
public class ConsoleUI {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final UserService userService;
    private final ResourceService resourceService;
    private final ReserveService reserveService;
    private final Scanner scanner;
    private User currentUser;

    public ConsoleUI(UserService userService, ResourceService resourceService, ReserveService reserveService) {
        this.userService = userService;
        this.resourceService = resourceService;
        this.reserveService = reserveService;
        this.scanner = new Scanner(System.in, StandardCharsets.UTF_8);
    }

    public static void main(String[] args) {
        // 装配依赖（依赖倒置：面向接口组装）
        UserDao userDao = new UserDaoImpl();
        ResourceDao resourceDao = new ResourceDaoImpl();
        ReserveDao reserveDao = new ReserveDaoImpl();
        UserService userService = new UserServiceImpl(userDao);
        ResourceService resourceService = new ResourceServiceImpl(resourceDao, reserveDao);
        ReserveService reserveService = new ReserveServiceImpl(reserveDao, resourceDao);

        // 首次运行初始化内置数据
        userService.initDefaultData();
        resourceService.initDefaultData();

        ConsoleUI ui = new ConsoleUI(userService, resourceService, reserveService);
        ui.start();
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
                        Result<User> loginResult = userService.login(username, password);
                        System.out.println(loginResult.getMsg());
                        if (loginResult.isSuccess()) {
                            currentUser = loginResult.getData();
                            showRoleMenu();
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
                        Result<User> regResult = userService.register(username, password, role);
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

    private void showRoleMenu() {
        boolean isAdmin = "admin".equals(currentUser.getRole());
        while (true) {
            System.out.println("===== " + (isAdmin ? "管理员" : "学生") + "菜单 =====");
            if (isAdmin) {
                System.out.println("1. 新增校园资源");
                System.out.println("2. 查询全部资源列表");
                System.out.println("3. 修改资源信息");
                System.out.println("4. 删除资源");
                System.out.println("5. 按名称模糊查询资源");
                System.out.println("6. 查询全部预约记录");
                System.out.println("7. 查看待审核预约列表");
                System.out.println("8. 预约审核操作（通过/驳回）");
                System.out.println("9. 按条件查询预约");
            } else {
                System.out.println("1. 查询【可预约】资源列表");
                System.out.println("2. 提交预约申请");
                System.out.println("3. 查询我的预约列表");
                System.out.println("4. 取消预约申请");
            }
            System.out.println("0. 退出登录");
            System.out.print("请选择：");
            String choice = scanner.nextLine();

            try {
                if (isAdmin) {
                    handleAdminMenu(choice);
                } else {
                    handleStudentMenu(choice);
                }
                if ("0".equals(choice)) {
                    System.out.println("已退出登录。");
                    currentUser = null;
                    return;
                }
            } catch (BusinessException e) {
                System.out.println(e.getMessage());
            }
        }
    }

    private void handleAdminMenu(String choice) {
        switch (choice) {
            case "1": {
                System.out.print("请输入资源名称：");
                String name = scanner.nextLine();
                System.out.print("请输入资源类型（教室/实验室/设备/场地）：");
                String type = scanner.nextLine();
                System.out.print("请输入位置：");
                String location = scanner.nextLine();
                System.out.print("请输入资源描述（可留空）：");
                String description = scanner.nextLine();
                Result<CampusResource> r = resourceService.add(currentUser, name, type, location, description);
                System.out.println(r.getMsg());
                if (r.isSuccess() && r.getData() != null) {
                    System.out.println(r.getData().toString());
                }
                break;
            }
            case "2": {
                Result<List<CampusResource>> r = resourceService.listAll(currentUser);
                System.out.println(r.getMsg());
                if (r.isSuccess() && r.getData() != null) {
                    if (r.getData().isEmpty()) {
                        System.out.println("暂无资源数据。");
                    } else {
                        System.out.println("===== 全部资源列表 =====");
                        for (CampusResource res : r.getData()) {
                            System.out.println("ID=" + res.getId() + " | 名称=" + res.getName() + " | 类型=" + res.getType()
                                    + " | 状态=" + res.getStatus() + " | 位置=" + res.getLocation());
                        }
                    }
                }
                break;
            }
            case "3": {
                System.out.print("请输入要修改的资源 ID：");
                String id = scanner.nextLine();
                System.out.print("请输入新名称（回车不修改）：");
                String name = scanner.nextLine();
                System.out.print("请输入新类型（回车不修改）：");
                String type = scanner.nextLine();
                System.out.print("请输入新位置（回车不修改）：");
                String location = scanner.nextLine();
                System.out.print("请输入新状态 AVAILABLE/OCCUPIED/DISABLED（回车不修改）：");
                String status = scanner.nextLine();
                Result<CampusResource> r = resourceService.update(currentUser, id, name, type, location, status);
                System.out.println(r.getMsg());
                if (r.isSuccess() && r.getData() != null) {
                    System.out.println(r.getData().toString());
                }
                break;
            }
            case "4": {
                System.out.print("请输入要删除的资源 ID：");
                String id = scanner.nextLine();
                Result<Void> r = resourceService.delete(currentUser, id);
                System.out.println(r.getMsg());
                break;
            }
            case "5": {
                System.out.print("请输入查询关键词（可留空查询全部）：");
                String keyword = scanner.nextLine();
                Result<List<CampusResource>> r = resourceService.searchByName(currentUser, keyword);
                System.out.println(r.getMsg());
                if (r.isSuccess() && r.getData() != null) {
                    if (r.getData().isEmpty()) {
                        System.out.println("未找到匹配资源。");
                    } else {
                        for (CampusResource res : r.getData()) {
                            System.out.println("ID=" + res.getId() + " | 名称=" + res.getName() + " | 类型=" + res.getType()
                                    + " | 状态=" + res.getStatus() + " | 位置=" + res.getLocation());
                        }
                    }
                }
                break;
            }
            case "6": {
                Result<List<ReserveRecord>> r = reserveService.listAll(currentUser);
                System.out.println(r.getMsg());
                if (r.isSuccess() && r.getData() != null) {
                    if (r.getData().isEmpty()) {
                        System.out.println("暂无预约记录。");
                    } else {
                        System.out.println("===== 全部预约记录 =====");
                        printReserveList(r.getData());
                    }
                }
                break;
            }
            case "7": {
                Result<List<ReserveRecord>> r = reserveService.listPending(currentUser);
                System.out.println(r.getMsg());
                if (r.isSuccess() && r.getData() != null) {
                    if (r.getData().isEmpty()) {
                        System.out.println("暂无待审核预约。");
                    } else {
                        System.out.println("===== 待审核预约列表 =====");
                        printReserveList(r.getData());
                    }
                }
                break;
            }
            case "8": {
                System.out.print("请输入要审核的预约记录 ID：");
                String recordId = scanner.nextLine();
                System.out.println("请选择审核结果：1.通过  2.驳回");
                System.out.print("请选择：");
                String auditChoice = scanner.nextLine();
                String rejectReason = null;
                if ("2".equals(auditChoice)) {
                    System.out.print("请输入驳回原因：");
                    rejectReason = scanner.nextLine();
                }
                if ("1".equals(auditChoice) || "2".equals(auditChoice)) {
                    Result<Void> r = reserveService.audit(currentUser, recordId, "1".equals(auditChoice), rejectReason);
                    System.out.println(r.getMsg());
                } else {
                    System.out.println("审核失败：无效选项，请选择 1 或 2！");
                }
                break;
            }
            case "9": {
                System.out.print("请输入资源 ID 筛选（回车跳过）：");
                String rid = scanner.nextLine();
                System.out.print("请输入申请人用户名筛选（回车跳过）：");
                String applicant = scanner.nextLine();
                System.out.print("请输入预约状态筛选 PENDING/PASS/REJECT/CANCEL（回车跳过）：");
                String statusStr = scanner.nextLine();
                Result<List<ReserveRecord>> r = reserveService.search(currentUser, rid, applicant, statusStr);
                System.out.println(r.getMsg());
                if (r.isSuccess() && r.getData() != null) {
                    if (r.getData().isEmpty()) {
                        System.out.println("未找到匹配的预约记录。");
                    } else {
                        printReserveList(r.getData());
                    }
                }
                break;
            }
            case "0":
                break;
            default:
                System.out.println("无效选项，请重新选择！");
        }
    }

    private void handleStudentMenu(String choice) {
        switch (choice) {
            case "1": {
                Result<List<CampusResource>> r = resourceService.listAvailable();
                System.out.println(r.getMsg());
                if (r.isSuccess() && r.getData() != null) {
                    if (r.getData().isEmpty()) {
                        System.out.println("暂无可预约资源。");
                    } else {
                        System.out.println("===== 可预约资源列表 =====");
                        for (CampusResource res : r.getData()) {
                            System.out.println("ID=" + res.getId() + " | 名称=" + res.getName() + " | 类型=" + res.getType()
                                    + " | 位置=" + res.getLocation());
                        }
                    }
                }
                break;
            }
            case "2": {
                // 先展示可预约资源，便于学生选择 ID
                Result<List<CampusResource>> avail = resourceService.listAvailable();
                System.out.println(avail.getMsg());
                if (avail.isSuccess() && avail.getData() != null && !avail.getData().isEmpty()) {
                    System.out.println("===== 可预约资源列表 =====");
                    for (CampusResource res : avail.getData()) {
                        System.out.println("ID=" + res.getId() + " | 名称=" + res.getName() + " | 类型=" + res.getType()
                                + " | 位置=" + res.getLocation());
                    }
                }
                System.out.print("请输入要预约的资源 ID：");
                String resourceId = scanner.nextLine();
                System.out.print("请输入预约开始时间（格式：yyyy-MM-dd HH:mm）：");
                String startStr = scanner.nextLine();
                System.out.print("请输入预约结束时间（格式：yyyy-MM-dd HH:mm）：");
                String endStr = scanner.nextLine();
                System.out.print("请输入预约备注（可留空）：");
                String remark = scanner.nextLine();
                LocalDateTime start = parseTime(startStr);
                LocalDateTime end = parseTime(endStr);
                Result<ReserveRecord> r = reserveService.apply(currentUser, resourceId, start, end, remark);
                System.out.println(r.getMsg());
                break;
            }
            case "3": {
                Result<List<ReserveRecord>> r = reserveService.listMy(currentUser);
                System.out.println(r.getMsg());
                if (r.isSuccess() && r.getData() != null) {
                    if (r.getData().isEmpty()) {
                        System.out.println("您暂无预约记录。");
                    } else {
                        System.out.println("===== 我的预约记录 =====");
                        printReserveList(r.getData());
                    }
                }
                break;
            }
            case "4": {
                System.out.print("请输入要取消的预约记录 ID：");
                String recordId = scanner.nextLine();
                Result<Void> r = reserveService.cancel(currentUser, recordId);
                System.out.println(r.getMsg());
                break;
            }
            case "0":
                break;
            default:
                System.out.println("无效选项，请重新选择！");
        }
    }

    private LocalDateTime parseTime(String input) {
        try {
            return LocalDateTime.parse(input.trim(), TIME_FMT);
        } catch (Exception e) {
            throw new ParamEmptyException("时间格式错误，请使用 yyyy-MM-dd HH:mm 格式（如 2026-12-01 09:00）！");
        }
    }

    private void printReserveList(List<ReserveRecord> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        for (ReserveRecord r : list) {
            System.out.println(r.toString());
        }
    }
}
