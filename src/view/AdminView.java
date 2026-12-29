package view;

import common.BusinessException;
import common.Result;
import controller.OperationLogController;
import controller.ReserveController;
import controller.ResourceController;
import entity.CampusResource;
import entity.OperationLogRecord;
import entity.ReserveRecord;
import entity.ResourceStatDTO;
import entity.User;
import enums.ReserveStatus;

import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * 管理员视图（MVC-View 层）：管理员菜单与交互。
 * 仅负责输入采集与结果展示，业务全部经 ResourceController / ReserveController 中转。
 */
public class AdminView {

    private final Scanner scanner;
    private final User currentUser;
    private final ResourceController resourceController;
    private final ReserveController reserveController;
    private final OperationLogController operationLogController;

    public AdminView(Scanner scanner, User currentUser,
                     ResourceController resourceController, ReserveController reserveController,
                     OperationLogController operationLogController) {
        this.scanner = scanner;
        this.currentUser = currentUser;
        this.resourceController = resourceController;
        this.reserveController = reserveController;
        this.operationLogController = operationLogController;
    }

    public void show() {
        while (true) {
            System.out.println("===== 管理员菜单 =====");
            System.out.println("1. 新增校园资源");
            System.out.println("2. 查询全部资源列表");
            System.out.println("3. 修改资源信息");
            System.out.println("4. 删除资源");
            System.out.println("5. 按名称模糊查询资源");
            System.out.println("6. 查询全部预约记录");
            System.out.println("7. 查看待审核预约列表");
            System.out.println("8. 预约审核操作（通过/驳回）");
            System.out.println("9. 按条件查询预约");
            System.out.println("10. 查看所有资源预约统计报表");
            System.out.println("11. 查看热门资源 TOP 排行");
            System.out.println("12. 查看全部用户预约统计");
            System.out.println("13. 查看全局预约状态汇总");
            System.out.println("14. 查询全部操作日志（按时间倒序）");
            System.out.println("15. 按用户名筛选操作日志");
            System.out.println("0. 退出登录");
            System.out.print("请选择：");
            String choice = scanner.nextLine();

            try {
                handle(choice);
                if ("0".equals(choice)) {
                    System.out.println("已退出登录。");
                    return;
                }
            } catch (BusinessException e) {
                System.out.println(e.getMessage());
            }
        }
    }

    private void handle(String choice) {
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
                Result<CampusResource> r = resourceController.add(currentUser, name, type, location, description);
                System.out.println(r.getMsg());
                if (r.isSuccess() && r.getData() != null) {
                    System.out.println(r.getData().toString());
                }
                break;
            }
            case "2": {
                Result<List<CampusResource>> r = resourceController.listAll(currentUser);
                System.out.println(r.getMsg());
                if (r.isSuccess() && r.getData() != null) {
                    if (r.getData().isEmpty()) {
                        System.out.println("暂无资源数据。");
                    } else {
                        System.out.println("===== 全部资源列表 =====");
                        MainView.printResourceList(r.getData(), true);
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
                Result<CampusResource> r = resourceController.update(currentUser, id, name, type, location, status);
                System.out.println(r.getMsg());
                if (r.isSuccess() && r.getData() != null) {
                    System.out.println(r.getData().toString());
                }
                break;
            }
            case "4": {
                System.out.print("请输入要删除的资源 ID：");
                String id = scanner.nextLine();
                Result<Void> r = resourceController.delete(currentUser, id);
                System.out.println(r.getMsg());
                break;
            }
            case "5": {
                System.out.print("请输入查询关键词（可留空查询全部）：");
                String keyword = scanner.nextLine();
                Result<List<CampusResource>> r = resourceController.searchByName(currentUser, keyword);
                System.out.println(r.getMsg());
                if (r.isSuccess() && r.getData() != null) {
                    if (r.getData().isEmpty()) {
                        System.out.println("未找到匹配资源。");
                    } else {
                        MainView.printResourceList(r.getData(), true);
                    }
                }
                break;
            }
            case "6": {
                Result<List<ReserveRecord>> r = reserveController.listAll(currentUser);
                System.out.println(r.getMsg());
                if (r.isSuccess() && r.getData() != null) {
                    if (r.getData().isEmpty()) {
                        System.out.println("暂无预约记录。");
                    } else {
                        System.out.println("===== 全部预约记录 =====");
                        MainView.printReserveList(r.getData());
                    }
                }
                break;
            }
            case "7": {
                Result<List<ReserveRecord>> r = reserveController.listPending(currentUser);
                System.out.println(r.getMsg());
                if (r.isSuccess() && r.getData() != null) {
                    if (r.getData().isEmpty()) {
                        System.out.println("暂无待审核预约。");
                    } else {
                        System.out.println("===== 待审核预约列表 =====");
                        MainView.printReserveList(r.getData());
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
                    Result<Void> r = reserveController.audit(currentUser, recordId, "1".equals(auditChoice), rejectReason);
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
                Result<List<ReserveRecord>> r = reserveController.search(currentUser, rid, applicant, statusStr);
                System.out.println(r.getMsg());
                if (r.isSuccess() && r.getData() != null) {
                    if (r.getData().isEmpty()) {
                        System.out.println("未找到匹配的预约记录。");
                    } else {
                        MainView.printReserveList(r.getData());
                    }
                }
                break;
            }
            case "10": {
                Result<List<ResourceStatDTO>> r = reserveController.statByResource(currentUser);
                System.out.println(r.getMsg());
                if (r.isSuccess() && r.getData() != null) {
                    if (r.getData().isEmpty()) {
                        System.out.println("暂无统计数据。");
                    } else {
                        System.out.println("===== 资源预约统计报表（按通过数降序）=====");
                        printResourceStatList(r.getData());
                    }
                }
                break;
            }
            case "11": {
                System.out.print("请输入需要展示的热门排行条数（正整数）：");
                String nStr = scanner.nextLine();
                Result<List<ResourceStatDTO>> r = reserveController.topHotResources(currentUser, nStr);
                System.out.println(r.getMsg());
                if (r.isSuccess() && r.getData() != null) {
                    if (r.getData().isEmpty()) {
                        System.out.println("暂无统计数据。");
                    } else {
                        System.out.println("===== 热门资源 TOP 排行 =====");
                        printResourceStatList(r.getData());
                    }
                }
                break;
            }
            case "12": {
                Result<Map<String, long[]>> r = reserveController.statByUser(currentUser);
                System.out.println(r.getMsg());
                if (r.isSuccess() && r.getData() != null) {
                    if (r.getData().isEmpty()) {
                        System.out.println("暂无统计数据。");
                    } else {
                        System.out.println("===== 用户预约统计（按总提交数降序）=====");
                        printUserStatMap(r.getData());
                    }
                }
                break;
            }
            case "13": {
                Result<Map<ReserveStatus, Long>> r = reserveController.statGlobalOverview(currentUser);
                System.out.println(r.getMsg());
                if (r.isSuccess() && r.getData() != null) {
                    System.out.println("===== 全局预约状态汇总 =====");
                    printGlobalOverview(r.getData());
                }
                break;
            }
            case "14": {
                Result<List<OperationLogRecord>> r = operationLogController.listAll(currentUser);
                System.out.println(r.getMsg());
                if (r.isSuccess() && r.getData() != null) {
                    if (r.getData().isEmpty()) {
                        System.out.println("暂无操作日志。");
                    } else {
                        System.out.println("===== 全部操作日志（按操作时间倒序）=====");
                        printLogList(r.getData());
                    }
                }
                break;
            }
            case "15": {
                System.out.print("请输入要筛选的用户名：");
                String username = scanner.nextLine();
                Result<List<OperationLogRecord>> r = operationLogController.listByUsername(currentUser, username);
                System.out.println(r.getMsg());
                if (r.isSuccess() && r.getData() != null) {
                    if (r.getData().isEmpty()) {
                        System.out.println("该用户暂无操作日志。");
                    } else {
                        System.out.println("===== 用户操作日志（按操作时间倒序）=====");
                        printLogList(r.getData());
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

    // ===== View 层纯展示辅助（仅打印，不含业务逻辑）=====

    private void printResourceStatList(List<ResourceStatDTO> list) {
        for (ResourceStatDTO dto : list) {
            System.out.println(dto.toString());
        }
    }

    private void printUserStatMap(Map<String, long[]> map) {
        for (Map.Entry<String, long[]> e : map.entrySet()) {
            long[] v = e.getValue();
            System.out.println("用户=" + e.getKey() + " | 总提交=" + v[0] + " | 通过=" + v[1] + " | 驳回=" + v[2]);
        }
    }

    private void printGlobalOverview(Map<ReserveStatus, Long> map) {
        for (ReserveStatus s : ReserveStatus.values()) {
            System.out.println(s.getText() + "(" + s + ")：" + map.getOrDefault(s, 0L) + " 条");
        }
    }

    private void printLogList(List<OperationLogRecord> list) {
        for (OperationLogRecord log : list) {
            System.out.println(log.toString());
        }
    }
}
