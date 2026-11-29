import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * 系统主启动类（V2.1 统一返回结果封装 Result）
 * 增量改造（基于 V2.0）：用户、资源模块全部业务方法统一返回 Result<T>，
 * 不再裸返回 boolean / null / 原始对象；业务层抛异常，方法内捕获转为 Result.fail，
 * 控制台层只读取 Result 的 success / msg / data 进行展示。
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
                        Result<User> loginResult = login(scanner);
                        System.out.println(loginResult.getMsg());
                        if (loginResult.isSuccess()) {
                            showRoleMenu(scanner);
                        }
                        break;
                    case "2":
                        Result<User> regResult = register(scanner);
                        System.out.println(regResult.getMsg());
                        if (regResult.isSuccess() && regResult.getData() != null) {
                            System.out.println(regResult.getData().toString());
                        }
                        break;
                    case "0":
                        System.out.println("已退出系统，再见！");
                        scanner.close();
                        return;
                    default:
                        System.out.println("无效选项，请重新选择！");
                }
            } catch (BusinessException e) {
                // 顶层兜底：未被 Result 化的逃逸异常，统一输出友好提示，屏蔽底层堆栈
                System.out.println(e.getMessage());
            }
        }
    }

    // 登录成功后根据角色展示对应菜单（控制台层：只读取 Result 展示，不写业务逻辑）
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
                        case "1": {
                            Result<CampusResource> r = addResource(scanner);
                            System.out.println(r.getMsg());
                            if (r.isSuccess() && r.getData() != null) {
                                System.out.println(r.getData().toString());
                            }
                            break;
                        }
                        case "2": {
                            Result<List<CampusResource>> r = listAllResources();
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
                            Result<CampusResource> r = updateResource(scanner);
                            System.out.println(r.getMsg());
                            if (r.isSuccess() && r.getData() != null) {
                                System.out.println(r.getData().toString());
                            }
                            break;
                        }
                        case "4": {
                            Result<Void> r = deleteResource(scanner);
                            System.out.println(r.getMsg());
                            break;
                        }
                        case "0":
                            System.out.println("已退出登录。");
                            currentUser = null;
                            return;
                        default:
                            System.out.println("无效选项，请重新选择！");
                    }
                } else {
                    switch (choice) {
                        case "1": {
                            Result<List<CampusResource>> r = listAvailableResources();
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
                        case "0":
                            System.out.println("已退出登录。");
                            currentUser = null;
                            return;
                        default:
                            System.out.println("无效选项，请重新选择！");
                    }
                }
            } catch (BusinessException e) {
                // 子菜单兜底：操作失败仍停留在当前菜单，屏蔽底层堆栈
                System.out.println(e.getMessage());
            }
        }
    }

    // ===================== 用户模块（返回值标准化为 Result） =====================

    private static Result<User> login(Scanner scanner) {
        try {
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
            return Result.success("登录成功！欢迎您，【" + roleText + "】" + matched.getUsername(), matched);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    private static Result<User> register(Scanner scanner) {
        try {
            System.out.print("请输入用户名：");
            String username = scanner.nextLine();
            System.out.print("请输入密码：");
            String password = scanner.nextLine();
            System.out.println("请选择角色：1.管理员  2.学生");
            System.out.print("请选择：");
            String roleChoice = scanner.nextLine();
            String role = "1".equals(roleChoice) ? "admin" : "student";

            // 数据校验：失败主动抛出自定义异常，由本方法捕获转为 Result.fail
            validateUsername(username);
            validatePassword(password);

            // 用户名唯一查重
            for (User u : userList) {
                if (u.getUsername().equals(username)) {
                    throw new UserExistsException("注册失败：用户名已存在，禁止重复注册！");
                }
            }

            User user = new User(username, password, role, LocalDateTime.now());
            userList.add(user);
            FileUtil.saveUsers(userList);
            return Result.success("注册成功！用户信息如下：", user);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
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

    // ===================== 资源模块（返回值标准化为 Result） =====================

    // 权限校验：仅管理员可执行写操作（落实"学生越权抛异常"规则）
    private static void checkAdminPermission() {
        if (currentUser == null || !"admin".equals(currentUser.getRole())) {
            throw new NoPermissionException("权限不足：仅管理员可执行该操作！");
        }
    }

    // 生成全局唯一资源 ID（递增整数）—— 内部工具方法，非业务结果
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

    // 按 ID 查找资源：找到返回 success 携带对象，找不到返回 fail
    private static Result<CampusResource> findResourceById(String id) {
        try {
            for (CampusResource r : resourceList) {
                if (r.getId().equals(id)) {
                    return Result.success("查询成功", r);
                }
            }
            throw new ResourceNotFoundException("操作失败：ID 为 " + id + " 的资源不存在！");
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    // 校验状态只能在规定三种之间切换
    private static void validateStatus(String status) {
        if (!STATUS_AVAILABLE.equals(status) && !STATUS_OCCUPIED.equals(status) && !STATUS_DISABLED.equals(status)) {
            throw new ParamEmptyException("状态非法：仅支持 AVAILABLE / OCCUPIED / DISABLED！");
        }
    }

    // 检查资源是否存在预约记录（预约模块尚未开发，预留扩展点；待后续任务填充）
    private static boolean hasReservation(String resourceId) {
        return false;
    }

    // 新增校园资源
    private static Result<CampusResource> addResource(Scanner scanner) {
        try {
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
            return Result.success("新增成功！资源信息：", r);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    // 查询全部资源列表（管理员）
    private static Result<List<CampusResource>> listAllResources() {
        try {
            checkAdminPermission();
            return Result.success("查询全部资源成功", new ArrayList<>(resourceList));
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    // 查询【可预约】资源列表（学生只读，自动过滤占用/停用）
    private static Result<List<CampusResource>> listAvailableResources() {
        List<CampusResource> available = new ArrayList<>();
        for (CampusResource r : resourceList) {
            if (STATUS_AVAILABLE.equals(r.getStatus())) {
                available.add(r);
            }
        }
        return Result.success("查询可预约资源成功", available);
    }

    // 修改资源信息
    private static Result<CampusResource> updateResource(Scanner scanner) {
        try {
            checkAdminPermission();
            System.out.print("请输入要修改的资源 ID：");
            String id = scanner.nextLine();
            Result<CampusResource> fr = findResourceById(id);
            if (!fr.isSuccess()) {
                return Result.fail(fr.getMsg());
            }
            CampusResource r = fr.getData();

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
            return Result.success("修改成功！", r);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    // 删除资源
    private static Result<Void> deleteResource(Scanner scanner) {
        try {
            checkAdminPermission();
            System.out.print("请输入要删除的资源 ID：");
            String id = scanner.nextLine();
            Result<CampusResource> fr = findResourceById(id);
            if (!fr.isSuccess()) {
                return Result.fail(fr.getMsg());
            }
            CampusResource r = fr.getData();
            if (hasReservation(id)) {
                throw new BusinessException("删除失败：该资源存在预约记录，禁止删除！");
            }
            resourceList.remove(r);
            FileUtil.saveResources(resourceList);
            return Result.success("删除成功！已删除资源：" + r.getName());
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }
}
