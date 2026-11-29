import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;
import java.util.stream.Collectors;

/**
 * 系统主启动类（V3.0 资源预约核心业务）
 * 增量改造（基于 V2.2）：新增预约记录实体与预约业务流程，完成核心业务闭环。
 * 学生可提交/查询/取消预约，管理员可查询全部/审核/按条件筛选预约；
 * 预约与资源状态联动（审核通过占用资源、取消恢复可预约、存在PASS预约禁止删资源）；
 * 所有业务方法统一返回 Result，查询/筛选全部使用 Stream + Lambda + Optional；
 * 业务校验失败抛自定义异常，顶层捕获包装为友好中文提示，不打印堆栈。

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
    // 内存存储全部预约记录
    private static List<ReserveRecord> reserveList = new ArrayList<>();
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
        // 程序启动：加载预约记录到内存集合（文件不存在返回空集合）
        reserveList = FileUtil.loadReserveRecords();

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
                System.out.println("5. 按名称模糊查询资源");
                System.out.println("6. 查询全部预约记录");
                System.out.println("7. 预约审核操作（按 recordId）");
                System.out.println("8. 按条件查询预约");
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
                        case "5": {
                            System.out.print("请输入查询关键词（可留空查询全部）：");
                            String keyword = scanner.nextLine();
                            Result<List<CampusResource>> r = searchResourcesByName(keyword);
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
                            Result<List<ReserveRecord>> r = listAllReserves();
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
                            Result<Void> r = auditReserve(scanner);
                            System.out.println(r.getMsg());
                            break;
                        }
                        case "8": {
                            Result<List<ReserveRecord>> r = searchReserves(scanner);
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
                        case "2": {
                            Result<ReserveRecord> r = applyReserve(scanner);
                            System.out.println(r.getMsg());
                            break;
                        }
                        case "3": {
                            Result<List<ReserveRecord>> r = listMyReserves();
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
                            Result<Void> r = cancelReserve(scanner);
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
                }
            } catch (BusinessException e) {
                // 子菜单兜底：操作失败仍停留在当前菜单，屏蔽底层堆栈
                System.out.println(e.getMessage());
            }
        }
    }

    // ===================== 用户模块（返回值标准化为 Result，保持不变） =====================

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

            validateUsername(username);
            validatePassword(password);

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

    // ===================== 资源模块（查询部分：Stream + Lambda + Optional 重构） =====================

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

    // 按 ID 查找资源：使用 Stream 查找 + Optional 显式处理空值，杜绝空指针
    private static Result<CampusResource> findResourceById(String id) {
        try {
            // 旧 for 循环版本（保留对比）：
            // for (CampusResource r : resourceList) {
            //     if (r.getId().equals(id)) {
            //         return Result.success("查询成功", r);
            //     }
            // }
            // throw new ResourceNotFoundException("操作失败：ID 为 " + id + " 的资源不存在！");
            Optional<CampusResource> opt = resourceList.stream()
                    .filter(r -> r.getId().equals(id))
                    .findFirst();
            // 使用 isPresent 判断是否存在
            if (opt.isPresent()) {
                return Result.success("查询成功", opt.get());
            }
            // 不存在则通过 orElseThrow 抛出业务异常（异常式空值处理）
            opt.orElseThrow(() -> new ResourceNotFoundException("操作失败：ID 为 " + id + " 的资源不存在！"));
            return Result.fail("操作失败：资源不存在！");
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

    // 检查资源是否存在【已通过 PASS】的预约记录（删除资源校验：存在PASS预约禁止删除）
    private static boolean hasReservation(String resourceId) {
        return reserveList.stream()
                .anyMatch(r -> resourceId.equals(r.getResourceId())
                        && ReserveStatus.PASS.equals(r.getStatus()));
    }

    // 新增校园资源（业务逻辑、持久化不变）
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

    // 查询全部资源列表（管理员）—— Stream 按 ID 升序排序后收集，结果与原集合顺序一致
    private static Result<List<CampusResource>> listAllResources() {
        try {
            checkAdminPermission();
            List<CampusResource> list = resourceList.stream()
                    .sorted(Comparator.comparing(CampusResource::getId))
                    .collect(Collectors.toList());
            return Result.success("查询全部资源成功", list);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    // 查询【可预约】资源列表（学生只读）—— Stream 筛选 + 排序
    private static Result<List<CampusResource>> listAvailableResources() {
        // 旧 for 循环版本（保留对比）：
        // List<CampusResource> available = new ArrayList<>();
        // for (CampusResource r : resourceList) {
        //     if (STATUS_AVAILABLE.equals(r.getStatus())) {
        //         available.add(r);
        //     }
        // }
        // return Result.success("查询可预约资源成功", available);
        List<CampusResource> available = resourceList.stream()
                .filter(r -> STATUS_AVAILABLE.equals(r.getStatus()))
                .sorted(Comparator.comparing(CampusResource::getId))
                .collect(Collectors.toList());
        return Result.success("查询可预约资源成功", available);
    }

    // 按名称模糊查询资源（忽略大小写），结果按 ID 升序排列——多条件：过滤 + 排序
    private static Result<List<CampusResource>> searchResourcesByName(String keyword) {
        try {
            checkAdminPermission();
            // Optional 处理关键词为空的情况，杜绝空指针
            String kw = Optional.ofNullable(keyword).orElse("");
            // 旧 for 循环版本（保留对比）：
            // List<CampusResource> result = new ArrayList<>();
            // for (CampusResource r : resourceList) {
            //     if (r.getName() != null && r.getName().toLowerCase().contains(kw.toLowerCase())) {
            //         result.add(r);
            //     }
            // }
            List<CampusResource> result = resourceList.stream()
                    .filter(r -> r.getName() != null
                            && r.getName().toLowerCase().contains(kw.toLowerCase()))
                    .sorted(Comparator.comparing(CampusResource::getId))
                    .collect(Collectors.toList());
            return Result.success("查询成功，共找到 " + result.size() + " 条资源", result);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    // 修改资源信息（业务逻辑、持久化不变）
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

    // 删除资源（业务逻辑、持久化不变）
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

    // ===================== 预约模块（V3.0 核心业务，统一返回 Result，查询用 Stream + Lambda + Optional） =====================

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // 权限校验：仅学生可执行预约申请 / 取消操作（管理员不能代替学生提交或取消）
    private static void checkStudentPermission() {
        if (currentUser == null || !"student".equals(currentUser.getRole())) {
            throw new NoPermissionException("权限不足：仅学生可执行该操作！");
        }
    }

    // 生成全局唯一预约记录 ID（递增整数）—— Stream 求最大值
    private static String generateRecordId() {
        int max = reserveList.stream()
                .mapToInt(r -> {
                    try {
                        return Integer.parseInt(r.getRecordId());
                    } catch (Exception e) {
                        return 0;
                    }
                })
                .max()
                .orElse(0);
        return String.valueOf(max + 1);
    }

    // 解析用户输入的时间字符串，格式错误抛业务异常（包装为友好提示）
    private static LocalDateTime parseTime(String input) {
        try {
            return LocalDateTime.parse(input.trim(), TIME_FMT);
        } catch (Exception e) {
            throw new ParamEmptyException("时间格式错误，请使用 yyyy-MM-dd HH:mm 格式（如 2026-12-01 09:00）！");
        }
    }

    // 按 recordId 查找预约记录：Stream 查找 + Optional 显式处理空值
    private static Result<ReserveRecord> findRecordById(String recordId) {
        try {
            Optional<ReserveRecord> opt = reserveList.stream()
                    .filter(r -> r.getRecordId().equals(recordId))
                    .findFirst();
            if (opt.isPresent()) {
                return Result.success("查询成功", opt.get());
            }
            opt.orElseThrow(() -> new RecordNotFoundException("操作失败：预约记录 " + recordId + " 不存在！"));
            return Result.fail("操作失败：预约记录不存在！");
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    // 控制台层：打印预约记录列表（仅视图展示）
    private static void printReserveList(List<ReserveRecord> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        for (ReserveRecord r : list) {
            System.out.println(r.toString());
        }
    }

    // 学生：提交预约申请（含时间合法性 + 冲突 + 资源状态校验）
    private static Result<ReserveRecord> applyReserve(Scanner scanner) {
        try {
            checkStudentPermission();
            // 先展示可预约资源，便于学生选择 ID
            Result<List<CampusResource>> avail = listAvailableResources();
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
            Result<CampusResource> fr = findResourceById(resourceId);
            if (!fr.isSuccess()) {
                return Result.fail(fr.getMsg());
            }
            CampusResource resource = fr.getData();
            if (!STATUS_AVAILABLE.equals(resource.getStatus())) {
                throw new ReserveStateException("预约失败：该资源当前状态为 " + resource.getStatus() + "，不可预约！");
            }

            System.out.print("请输入预约开始时间（格式：yyyy-MM-dd HH:mm）：");
            String startStr = scanner.nextLine();
            System.out.print("请输入预约结束时间（格式：yyyy-MM-dd HH:mm）：");
            String endStr = scanner.nextLine();
            System.out.print("请输入预约备注（可留空）：");
            String remark = scanner.nextLine();

            LocalDateTime start = parseTime(startStr);
            LocalDateTime end = parseTime(endStr);

            // 校验①：起止时间不能颠倒；结束时间不能早于当前时间
            if (!end.isAfter(start)) {
                throw new ParamEmptyException("预约失败：结束时间必须晚于开始时间！");
            }
            if (end.isBefore(LocalDateTime.now())) {
                throw new ParamEmptyException("预约失败：结束时间不能早于当前时间！");
            }

            // 校验②：时间冲突——同一资源已有【已通过 PASS】的预约且时间段重叠
            boolean conflict = reserveList.stream()
                    .anyMatch(r -> resourceId.equals(r.getResourceId())
                            && ReserveStatus.PASS.equals(r.getStatus())
                            && start.isBefore(r.getReserveEndTime())
                            && r.getReserveStartTime().isBefore(end));
            if (conflict) {
                throw new ReserveConflictException("预约失败：该资源在此时间段已有已通过的预约，时间冲突！");
            }

            ReserveRecord record = new ReserveRecord(generateRecordId(), resourceId, currentUser.getUsername(),
                    LocalDateTime.now(), start, end, ReserveStatus.PENDING, remark);
            reserveList.add(record);
            FileUtil.saveReserveRecords(reserveList);
            return Result.success("预约申请提交成功，等待管理员审核！", record);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    // 学生：查询我的预约列表——Stream 过滤申请人用户名
    private static Result<List<ReserveRecord>> listMyReserves() {
        try {
            checkStudentPermission();
            List<ReserveRecord> mine = reserveList.stream()
                    .filter(r -> currentUser.getUsername().equals(r.getApplicantUsername()))
                    .sorted(Comparator.comparing(ReserveRecord::getRecordId))
                    .collect(Collectors.toList());
            return Result.success("查询成功，共 " + mine.size() + " 条预约", mine);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    // 学生：取消预约申请（仅 PENDING / PASS 可取消；取消 PASS 需恢复资源为可预约）
    private static Result<Void> cancelReserve(Scanner scanner) {
        try {
            checkStudentPermission();
            System.out.print("请输入要取消的预约记录 ID：");
            String recordId = scanner.nextLine();
            Result<ReserveRecord> fr = findRecordById(recordId);
            if (!fr.isSuccess()) {
                return Result.fail(fr.getMsg());
            }
            ReserveRecord record = fr.getData();
            // 权限：只能取消自己的预约
            if (!currentUser.getUsername().equals(record.getApplicantUsername())) {
                throw new NoPermissionException("取消失败：只能取消自己的预约记录！");
            }
            ReserveStatus st = record.getStatus();
            if (st != ReserveStatus.PENDING && st != ReserveStatus.PASS) {
                throw new ReserveStateException("取消失败：仅待审核或已通过的预约可以取消，当前状态：" + st.getText());
            }
            boolean wasPass = (st == ReserveStatus.PASS);
            record.setStatus(ReserveStatus.CANCEL);
            // 业务联动：已通过的预约被取消 → 资源状态恢复为 AVAILABLE
            if (wasPass) {
                Result<CampusResource> resR = findResourceById(record.getResourceId());
                if (resR.isSuccess()) {
                    resR.getData().setStatus(STATUS_AVAILABLE);
                    FileUtil.saveResources(resourceList);
                }
            }
            FileUtil.saveReserveRecords(reserveList);
            return Result.success("取消预约成功！");
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    // 管理员：查询全部预约记录
    private static Result<List<ReserveRecord>> listAllReserves() {
        try {
            checkAdminPermission();
            List<ReserveRecord> list = reserveList.stream()
                    .sorted(Comparator.comparing(ReserveRecord::getRecordId))
                    .collect(Collectors.toList());
            return Result.success("查询成功，共 " + list.size() + " 条预约", list);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    // 管理员：预约审核操作（按 recordId）——通过则占用资源，驳回则资源不变
    private static Result<Void> auditReserve(Scanner scanner) {
        try {
            checkAdminPermission();
            System.out.print("请输入要审核的预约记录 ID：");
            String recordId = scanner.nextLine();
            Result<ReserveRecord> fr = findRecordById(recordId);
            if (!fr.isSuccess()) {
                return Result.fail(fr.getMsg());
            }
            ReserveRecord record = fr.getData();
            if (record.getStatus() != ReserveStatus.PENDING) {
                throw new ReserveStateException("审核失败：仅待审核(PENDING)的预约可以审核，当前状态：" + record.getStatus().getText());
            }
            System.out.println("请选择审核结果：1.通过  2.驳回");
            System.out.print("请选择：");
            String choice = scanner.nextLine();
            if ("1".equals(choice)) {
                record.setStatus(ReserveStatus.PASS);
                // 业务联动：审核通过 → 资源状态置为 OCCUPIED
                Result<CampusResource> resR = findResourceById(record.getResourceId());
                if (resR.isSuccess()) {
                    resR.getData().setStatus(STATUS_OCCUPIED);
                    FileUtil.saveResources(resourceList);
                }
                FileUtil.saveReserveRecords(reserveList);
                return Result.success("审核通过！该资源已置为占用状态。");
            } else if ("2".equals(choice)) {
                record.setStatus(ReserveStatus.REJECT);
                FileUtil.saveReserveRecords(reserveList);
                return Result.success("已驳回该预约申请，资源状态不变。");
            } else {
                throw new ParamEmptyException("审核失败：无效选项，请选择 1 或 2！");
            }
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    // 管理员：按条件查询预约（资源 ID / 申请人 / 预约状态）—— Stream 多条件过滤
    private static Result<List<ReserveRecord>> searchReserves(Scanner scanner) {
        try {
            checkAdminPermission();
            System.out.print("请输入资源 ID 筛选（回车跳过）：");
            String rid = scanner.nextLine();
            System.out.print("请输入申请人用户名筛选（回车跳过）：");
            String applicant = scanner.nextLine();
            System.out.print("请输入预约状态筛选 PENDING/PASS/REJECT/CANCEL（回车跳过）：");
            String statusStr = scanner.nextLine();

            // Optional 处理空筛选条件
            final String fRid = Optional.ofNullable(rid).filter(s -> !s.trim().isEmpty()).map(String::trim).orElse(null);
            final String fApplicant = Optional.ofNullable(applicant).filter(s -> !s.trim().isEmpty()).map(String::trim).orElse(null);
            final ReserveStatus fStatus;
            if (statusStr == null || statusStr.trim().isEmpty()) {
                fStatus = null;
            } else {
                try {
                    fStatus = ReserveStatus.valueOf(statusStr.trim().toUpperCase());
                } catch (Exception e) {
                    throw new ParamEmptyException("状态筛选值非法，请使用 PENDING/PASS/REJECT/CANCEL！");
                }
            }

            List<ReserveRecord> result = reserveList.stream()
                    .filter(r -> fRid == null || fRid.equals(r.getResourceId()))
                    .filter(r -> fApplicant == null || fApplicant.equals(r.getApplicantUsername()))
                    .filter(r -> fStatus == null || fStatus.equals(r.getStatus()))
                    .sorted(Comparator.comparing(ReserveRecord::getRecordId))
                    .collect(Collectors.toList());
            return Result.success("查询成功，共找到 " + result.size() + " 条预约", result);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }
}
