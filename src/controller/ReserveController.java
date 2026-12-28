package controller;

import common.Result;
import entity.ReserveRecord;
import entity.ResourceStatDTO;
import entity.User;
import enums.ReserveStatus;
import service.ReserveService;
import service.ReserveServiceImpl;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * 预约控制器（MVC-Controller 层）
 * 接收 View 传入的参数，做简单参数校验（如时间字符串解析），
 * 调用 Service 单例，将 Result 回传给 View。
 */
public class ReserveController {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ReserveService reserveService = ReserveServiceImpl.getInstance();

    public Result<List<ReserveRecord>> listAll(User currentUser) {
        return reserveService.listAll(currentUser);
    }

    public Result<List<ReserveRecord>> listMy(User currentUser) {
        return reserveService.listMy(currentUser);
    }

    public Result<List<ReserveRecord>> listPending(User currentUser) {
        return reserveService.listPending(currentUser);
    }

    public Result<List<ReserveRecord>> search(User currentUser, String resourceId, String applicant, String statusStr) {
        return reserveService.search(currentUser, resourceId, applicant, statusStr);
    }

    /**
     * 提交预约：Controller 负责把视图层读入的时间字符串解析为 LocalDateTime（参数校验），
     * 解析失败包装为 Result.fail 回传 View，不抛异常打断流程。
     */
    public Result<ReserveRecord> apply(User currentUser, String resourceId, String startStr, String endStr, String remark) {
        LocalDateTime start;
        LocalDateTime end;
        try {
            start = LocalDateTime.parse(startStr.trim(), TIME_FMT);
            end = LocalDateTime.parse(endStr.trim(), TIME_FMT);
        } catch (Exception e) {
            return Result.fail("时间格式错误，请使用 yyyy-MM-dd HH:mm 格式（如 2026-12-01 09:00）！");
        }
        return reserveService.apply(currentUser, resourceId, start, end, remark);
    }

    public Result<Void> cancel(User currentUser, String recordId) {
        return reserveService.cancel(currentUser, recordId);
    }

    public Result<Void> audit(User currentUser, String recordId, boolean pass, String rejectReason) {
        return reserveService.audit(currentUser, recordId, pass, rejectReason);
    }

    // ===== V4.1 统计报表转发（Controller 仅做参数校验与转发，不写聚合逻辑）=====

    public Result<List<ResourceStatDTO>> statByResource(User currentUser) {
        return reserveService.statByResource(currentUser);
    }

    /** 热门排行：Controller 负责把视图读入的条数字符串解析为 int（参数校验），解析失败包装为 Result.fail */
    public Result<List<ResourceStatDTO>> topHotResources(User currentUser, String nStr) {
        int n;
        try {
            n = Integer.parseInt(nStr.trim());
        } catch (Exception e) {
            return Result.fail("条数格式错误，请输入正整数！");
        }
        if (n <= 0) {
            return Result.fail("热门排行条数必须大于 0！");
        }
        return reserveService.topHotResources(currentUser, n);
    }

    public Result<Map<String, long[]>> statByUser(User currentUser) {
        return reserveService.statByUser(currentUser);
    }

    public Result<Map<ReserveStatus, Long>> statGlobalOverview(User currentUser) {
        return reserveService.statGlobalOverview(currentUser);
    }
}
