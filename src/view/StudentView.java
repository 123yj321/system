package view;

import common.BusinessException;
import common.Result;
import controller.ReserveController;
import controller.ResourceController;
import entity.CampusResource;
import entity.ReserveRecord;
import entity.User;

import java.util.List;
import java.util.Scanner;

/**
 * 学生视图（MVC-View 层）：学生菜单与交互。
 * 仅负责输入采集与结果展示，业务全部经 Controller 中转。
 */
public class StudentView {

    private final Scanner scanner;
    private final User currentUser;
    private final ResourceController resourceController;
    private final ReserveController reserveController;

    public StudentView(Scanner scanner, User currentUser,
                       ResourceController resourceController, ReserveController reserveController) {
        this.scanner = scanner;
        this.currentUser = currentUser;
        this.resourceController = resourceController;
        this.reserveController = reserveController;
    }

    public void show() {
        while (true) {
            System.out.println("===== 学生菜单 =====");
            System.out.println("1. 查询【可预约】资源列表");
            System.out.println("2. 提交预约申请");
            System.out.println("3. 查询我的预约列表");
            System.out.println("4. 取消预约申请");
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
                Result<List<CampusResource>> r = resourceController.listAvailable();
                System.out.println(r.getMsg());
                if (r.isSuccess() && r.getData() != null) {
                    if (r.getData().isEmpty()) {
                        System.out.println("暂无可预约资源。");
                    } else {
                        System.out.println("===== 可预约资源列表 =====");
                        MainView.printResourceList(r.getData(), false);
                    }
                }
                break;
            }
            case "2": {
                // 先展示可预约资源，便于学生选择 ID
                Result<List<CampusResource>> avail = resourceController.listAvailable();
                System.out.println(avail.getMsg());
                if (avail.isSuccess() && avail.getData() != null && !avail.getData().isEmpty()) {
                    System.out.println("===== 可预约资源列表 =====");
                    MainView.printResourceList(avail.getData(), false);
                }
                System.out.print("请输入要预约的资源 ID：");
                String resourceId = scanner.nextLine();
                System.out.print("请输入预约开始时间（格式：yyyy-MM-dd HH:mm）：");
                String startStr = scanner.nextLine();
                System.out.print("请输入预约结束时间（格式：yyyy-MM-dd HH:mm）：");
                String endStr = scanner.nextLine();
                System.out.print("请输入预约备注（可留空）：");
                String remark = scanner.nextLine();
                // 原始时间字符串交由 ReserveController 解析校验
                Result<ReserveRecord> r = reserveController.apply(currentUser, resourceId, startStr, endStr, remark);
                System.out.println(r.getMsg());
                break;
            }
            case "3": {
                Result<List<ReserveRecord>> r = reserveController.listMy(currentUser);
                System.out.println(r.getMsg());
                if (r.isSuccess() && r.getData() != null) {
                    if (r.getData().isEmpty()) {
                        System.out.println("您暂无预约记录。");
                    } else {
                        System.out.println("===== 我的预约记录 =====");
                        MainView.printReserveList(r.getData());
                    }
                }
                break;
            }
            case "4": {
                System.out.print("请输入要取消的预约记录 ID：");
                String recordId = scanner.nextLine();
                Result<Void> r = reserveController.cancel(currentUser, recordId);
                System.out.println(r.getMsg());
                break;
            }
            case "0":
                break;
            default:
                System.out.println("无效选项，请重新选择！");
        }
    }
}
