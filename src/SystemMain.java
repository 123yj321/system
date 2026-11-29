import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * 系统主启动类（V2.0 校园资源核心模块）
 * 增量改造（基于 V1.4）：在保留用户模块基础上，新增校园资源实体、内存管理、
 * resource.txt 持久化、角色权限控制。管理员拥有资源增删改查，学生仅查可预约资源。
 * 本阶段仍为单类实现（业务逻辑保留在主类），实体与工具类独立
 */
public class SystemMain {

    // 资源状态常量
    private static final String STATUS_AVAILABLE = "AVAILABLE";
    private static final String STATUS_OCCUPIED = "OCCUPIED";
    private static final String STATUS_DISABLED = "DISABLED";

    // 内存存储全部用户对象
    private static List<User> userList = new ArrayList<>();
    // 内存存储全部校园资源
    private static List<CampusResource> resourceList = new ArrayList<>();
    // 当前登录用户
    private static User currentUser;

    public static void main(String[] args) {
        // 程序启动：加载用户数据；首次运行初始化内置账号并落盘
        userList = FileUtil.loadUsers();
        if (userList.isEmpty()) {
            userList.add(new User("admin", "123456", "admin", LocalDateTime.now()));
            userList.add(new User("student", "123456", "student", LocalDateTime.now()));
            FileUtil.saveUsers(userList);
        }
        // 程序启动：加载资源数据；首次运行初始化示例资源并落盘
        resourceList = FileUtil.loadResources();
        if (resourceList.isEmpty()) {
            resourceList.add(new CampusResource("1", "一号会议室", "教室", STATUS_AVAILABLE, "教学楼A栋101", "可容纳20人"));
            resourceList.add(new CampusResource("2", "302实验室", "实验室", STATUS_OCCUPIED, "实验楼302", "配有计算机"));
            resourceList.add(new CampusResource("3", "投影仪A", "设备", STATUS_DISABLED, "器材室", "故障维修中"));
            FileUtil.saveResources(resourceList);
        }

        // 显式指定 UTF-8 解码输入，与文件读写编码保持一致
        Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8);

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
                        login(scanner);          // 登录失败抛异常，不会进入子菜单
                        showRoleMenu(scanner);   // 登录成功才进入角色菜单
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

    // 登录成功后根据角色展示对应菜单
    private static void showRoleMenu(Scanner scanner) {
        boolean isAdmin = "admin".equals(currentUser.getRole());
        while (true) {
            System.out.println("===== " + (isAdmin ? "管理员" : "学生") + "菜单 =====");
            if (isAdmin) {
                System.out.println("1. 新增校园资源");
                System.out.println("2. 查询全部资源列表");
                System.out.println("3. 修改资源信息");
                System.out.println("4. 删除资源");
            } else {
                System.out.println("1. 查询【可预约】资源列表");
            }
            System.out.println("0. 退出登录");
            System.out.print("请选择：");
            String choice = scanner.nextLine();

            try {
                if (isAdmin) {
                    switch (choice) {
                        case "1":
                            addResource(scanner);
                            break;
                        case "2":
                            listAllResources();
                            break;
                        case "3":
                            updateResource(scanner);
                            break;
                        case "4":
                            deleteResource(scanner);
                            break;
                        case "0":
                            System.out.println("已退出登录。");
                            currentUser = null;
                            return;
                        default:
                            System.out.println("无效选项，请重新选择！");
                    }
                } else {
                    switch (choice) {
                        case "1":
                            listAvailableResources();
                            break;
                        case "0":
                            System.out.println("已退出登录。");
                            currentUser = null;
                            return;
                        default:
                            System.out.println("无效选项，请重新选择！");
                    }
                }
            } catch (BusinessException e) {
                // 子菜单内统一捕获，操作失败仍停留在当前菜单
                System.out.println(e.getMessage());
            }
        }
    }

    // ===================== 用户模块（保留 V1.4 逻辑） =====================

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
        currentUser = matched;
        String roleText = "admin".equals(matched.getRole()) ? "管理员" : "学生";
        System.out.println("登录成功！欢迎您，【" + roleText + "】" + matched.getUsername());
    }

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

    private static void validateUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            throw new ParamEmptyException("注册失败：用户名不能为空！");
        }
    }

    private static void validatePassword(String password) {
        if (password == null || password.isEmpty()) {
            throw new ParamEmptyException("注册失败：密码不能为空！");
        }
        if (password.length() < 6) {
            throw new ParamEmptyException("注册失败：密码长度不能少于6位！");
        }
    }

    // ===================== 资源模块（V2.0 新增） =====================

    // 权限校验：仅管理员可执行写操作（落实"学生越权抛异常"规则）
    private static void checkAdminPermission() {
        if (currentUser == null || !"admin".equals(currentUser.getRole())) {
            throw new NoPermissionException("权限不足：仅管理员可执行该操作！");
        }
    }

    // 生成全局唯一资源 ID（递增整数）
    private static String generateResourceId() {
        int max = 0;
        for (CampusResource r : resourceList) {
            try {
                int n = Integer.parseInt(r.getId());
                if (n > max) {
                    max = n;
                }
            } catch (Exception ignored) {
            }
        }
        return String.valueOf(max + 1);
    }

    // 按 ID 查找资源，找不到抛自定义业务异常
    private static CampusResource findResourceById(String id) {
        for (CampusResource r : resourceList) {
            if (r.getId().equals(id)) {
                return r;
            }
        }
        throw new ResourceNotFoundException("操作失败：ID 为 " + id + " 的资源不存在！");
    }

    // 校验状态只能在规定三种之间切换
    private static void validateStatus(String status) {
        if (!STATUS_AVAILABLE.equals(status) && !STATUS_OCCUPIED.equals(status) && !STATUS_DISABLED.equals(status)) {
            throw new ParamEmptyException("状态非法：仅支持 AVAILABLE / OCCUPIED / DISABLED！");
        }
    }

    // 检查资源是否存在预约记录（V2.0 预约模块尚未开发，预留扩展点；待后续任务填充）
    private static boolean hasReservation(String resourceId) {
        return false;
    }

    // 新增校园资源
    private static void addResource(Scanner scanner) {
        checkAdminPermission();
        System.out.print("请输入资源名称：");
        String name = scanner.nextLine();
        System.out.print("请输入资源类型（教室/实验室/设备/场地）：");
        String type = scanner.nextLine();
        System.out.print("请输入位置：");
        String location = scanner.nextLine();
        System.out.print("请输入资源描述（可留空）：");
        String description = scanner.nextLine();

        if (name == null || name.trim().isEmpty()) {
            throw new ParamEmptyException("新增失败：资源名称不能为空！");
        }

        CampusResource r = new CampusResource(generateResourceId(), name.trim(), type, STATUS_AVAILABLE, location, description);
        resourceList.add(r);
        FileUtil.saveResources(resourceList);
        System.out.println("新增成功！资源信息：");
        System.out.println(r.toString());
    }

    // 查询全部资源列表（管理员）
    private static void listAllResources() {
        checkAdminPermission();
        if (resourceList.isEmpty()) {
            System.out.println("暂无资源数据。");
            return;
        }
        System.out.println("===== 全部资源列表 =====");
        for (CampusResource r : resourceList) {
            System.out.println("ID=" + r.getId() + " | 名称=" + r.getName() + " | 类型=" + r.getType()
                    + " | 状态=" + r.getStatus() + " | 位置=" + r.getLocation());
        }
    }

    // 查询【可预约】资源列表（学生只读，自动过滤占用/停用）
    private static void listAvailableResources() {
        System.out.println("===== 可预约资源列表 =====");
        boolean found = false;
        for (CampusResource r : resourceList) {
            if (STATUS_AVAILABLE.equals(r.getStatus())) {
                System.out.println("ID=" + r.getId() + " | 名称=" + r.getName() + " | 类型=" + r.getType()
                        + " | 位置=" + r.getLocation());
                found = true;
            }
        }
        if (!found) {
            System.out.println("暂无可预约资源。");
        }
    }

    // 修改资源信息
    private static void updateResource(Scanner scanner) {
        checkAdminPermission();
        System.out.print("请输入要修改的资源 ID：");
        String id = scanner.nextLine();
        CampusResource r = findResourceById(id);

        System.out.print("请输入新名称（回车不修改）：");
        String name = scanner.nextLine();
        System.out.print("请输入新类型（回车不修改）：");
        String type = scanner.nextLine();
        System.out.print("请输入新位置（回车不修改）：");
        String location = scanner.nextLine();
        System.out.print("请输入新状态 AVAILABLE/OCCUPIED/DISABLED（回车不修改）：");
        String status = scanner.nextLine();

        if (name != null && !name.isEmpty()) {
            r.setName(name);
        }
        if (type != null && !type.isEmpty()) {
            r.setType(type);
        }
        if (location != null && !location.isEmpty()) {
            r.setLocation(location);
        }
        if (status != null && !status.isEmpty()) {
            validateStatus(status);
            r.setStatus(status);
        }
        FileUtil.saveResources(resourceList);
        System.out.println("修改成功！");
        System.out.println(r.toString());
    }

    // 删除资源
    private static void deleteResource(Scanner scanner) {
        checkAdminPermission();
        System.out.print("请输入要删除的资源 ID：");
        String id = scanner.nextLine();
        CampusResource r = findResourceById(id);
        if (hasReservation(id)) {
            throw new BusinessException("删除失败：该资源存在预约记录，禁止删除！");
        }
        resourceList.remove(r);
        FileUtil.saveResources(resourceList);
        System.out.println("删除成功！已删除资源：" + r.getName());
    }
}
