package utils;

import entity.CampusResource;
import entity.OperationLogRecord;
import entity.ReserveRecord;
import entity.User;
import enums.ReserveStatus;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 文件操作工具类（V1.3 IO 文件持久化）
 * 统一封装数据文件的读写，业务代码不直接操作 IO 流（迪米特法则）。
 */
public class FileUtil {

    private static final String USER_FILE = "user.txt";
    private static final String RESOURCE_FILE = "resource.txt";
    private static final String RESERVE_FILE = "reserve.txt";
    private static final String OPERATION_LOG_FILE = "operation_log.txt";
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter RESERVE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private FileUtil() {
    }

    public static List<User> loadUsers() {
        List<User> list = new ArrayList<>();
        File file = new File(USER_FILE);
        if (!file.exists()) {
            return list;
        }
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }
                User user = parseUser(line);
                if (user != null) {
                    list.add(user);
                }
            }
        } catch (IOException e) {
            // 加载失败静默返回空集合；IO 输出统一收敛到 View 层
        }
        return list;
    }

    // V5.0 并发安全：文件写入方法全部 synchronized（锁 FileUtil.class），串行化多线程对同一/不同文件的写入，
    // 避免多线程并发写同一文件导致内容交错、覆盖损坏；读取仅在启动单线程执行，无需加锁。
    public static synchronized void saveUsers(List<User> list) {
        try (BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(USER_FILE), StandardCharsets.UTF_8))) {
            if (list != null) {
                for (User u : list) {
                    bw.write(formatUser(u));
                    bw.newLine();
                }
            }
        } catch (IOException e) {
            // 保存失败静默；IO 输出统一收敛到 View 层
        }
    }

    private static String formatUser(User u) {
        String time = u.getRegisterTime() == null ? "" : u.getRegisterTime().format(FMT);
        return safe(u.getUsername()) + "," + safe(u.getPassword()) + "," + safe(u.getRole()) + "," + time;
    }

    private static User parseUser(String line) {
        String[] parts = line.split(",", -1);
        if (parts.length < 4) {
            return null;
        }
        User u = new User();
        u.setUsername(parts[0]);
        u.setPassword(parts[1]);
        u.setRole(parts[2]);
        String time = parts[3];
        if (time != null && !time.isEmpty()) {
            try {
                u.setRegisterTime(LocalDateTime.parse(time, FMT));
            } catch (Exception e) {
                u.setRegisterTime(null);
            }
        }
        return u;
    }

    public static List<CampusResource> loadResources() {
        List<CampusResource> list = new ArrayList<>();
        File file = new File(RESOURCE_FILE);
        if (!file.exists()) {
            return list;
        }
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }
                CampusResource r = parseResource(line);
                if (r != null) {
                    list.add(r);
                }
            }
        } catch (IOException e) {
            // 加载失败静默返回空集合；IO 输出统一收敛到 View 层
        }
        return list;
    }

    public static synchronized void saveResources(List<CampusResource> list) {
        try (BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(RESOURCE_FILE), StandardCharsets.UTF_8))) {
            if (list != null) {
                for (CampusResource r : list) {
                    bw.write(formatResource(r));
                    bw.newLine();
                }
            }
        } catch (IOException e) {
            // 保存失败静默；IO 输出统一收敛到 View 层
        }
    }

    private static String formatResource(CampusResource r) {
        return safe(r.getId()) + "," + safe(r.getName()) + "," + safe(r.getType()) + ","
                + safe(r.getStatus()) + "," + safe(r.getLocation()) + "," + safe(r.getDescription());
    }

    private static CampusResource parseResource(String line) {
        String[] parts = line.split(",", 6);
        if (parts.length < 5) {
            return null;
        }
        CampusResource r = new CampusResource();
        r.setId(parts[0]);
        r.setName(parts[1]);
        r.setType(parts[2]);
        r.setStatus(parts[3]);
        r.setLocation(parts[4]);
        r.setDescription(parts.length >= 6 ? parts[5] : "");
        return r;
    }

    public static List<ReserveRecord> loadReserveRecords() {
        List<ReserveRecord> list = new ArrayList<>();
        File file = new File(RESERVE_FILE);
        if (!file.exists()) {
            return list;
        }
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }
                ReserveRecord r = parseReserveRecord(line);
                if (r != null) {
                    list.add(r);
                }
            }
        } catch (IOException e) {
            // 加载失败静默返回空集合；IO 输出统一收敛到 View 层
        }
        return list;
    }

    public static synchronized void saveReserveRecords(List<ReserveRecord> list) {
        try (BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(RESERVE_FILE), StandardCharsets.UTF_8))) {
            if (list != null) {
                for (ReserveRecord r : list) {
                    bw.write(formatReserveRecord(r));
                    bw.newLine();
                }
            }
        } catch (IOException e) {
            // 保存失败静默；IO 输出统一收敛到 View 层
        }
    }

    private static String formatReserveRecord(ReserveRecord r) {
        return safe(r.getRecordId()) + "," + safe(r.getResourceId()) + "," + safe(r.getApplicantUsername())
                + "," + (r.getApplyTime() == null ? "" : r.getApplyTime().format(RESERVE_TIME_FMT))
                + "," + (r.getReserveStartTime() == null ? "" : r.getReserveStartTime().format(RESERVE_TIME_FMT))
                + "," + (r.getReserveEndTime() == null ? "" : r.getReserveEndTime().format(RESERVE_TIME_FMT))
                + "," + (r.getStatus() == null ? "" : r.getStatus().name())
                + "," + safe(r.getRemark())
                + "," + safe(r.getRejectReason())
                + "," + (r.getAuditTime() == null ? "" : r.getAuditTime().format(RESERVE_TIME_FMT));
    }

    private static ReserveRecord parseReserveRecord(String line) {
        // 兼容旧版数据（8 字段，无 rejectReason/auditTime）：缺省字段置空
        String[] parts = line.split(",", 10);
        if (parts.length < 7) {
            return null;
        }
        try {
            ReserveRecord r = new ReserveRecord();
            r.setRecordId(parts[0]);
            r.setResourceId(parts[1]);
            r.setApplicantUsername(parts[2]);
            r.setApplyTime(LocalDateTime.parse(parts[3], RESERVE_TIME_FMT));
            r.setReserveStartTime(LocalDateTime.parse(parts[4], RESERVE_TIME_FMT));
            r.setReserveEndTime(LocalDateTime.parse(parts[5], RESERVE_TIME_FMT));
            r.setStatus(ReserveStatus.valueOf(parts[6]));
            r.setRemark(parts.length >= 8 ? parts[7] : "");
            r.setRejectReason(parts.length >= 9 ? parts[8] : "");
            if (parts.length >= 10 && parts[9] != null && !parts[9].isEmpty()) {
                try {
                    r.setAuditTime(LocalDateTime.parse(parts[9], RESERVE_TIME_FMT));
                } catch (Exception ignore) {
                    r.setAuditTime(null);
                }
            }
            return r;
        } catch (Exception e) {
            return null;
        }
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    // ===================== V4.2 操作日志持久化 =====================
    // 文件格式（8 字段，逗号分隔）：
    //   logId,username,operateTime,methodFullName,operationDesc,params,resultInfo,exceptionMsg
    // 自由文本字段（params/resultInfo/exceptionMsg 等）可能含逗号，写入前用 esc() 转义为全角逗号，
    // 读取时用 unesc() 还原，保证字段数稳定、可正确切分。

    public static List<OperationLogRecord> loadOperationLogs() {
        List<OperationLogRecord> list = new ArrayList<>();
        File file = new File(OPERATION_LOG_FILE);
        if (!file.exists()) {
            return list;
        }
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }
                OperationLogRecord r = parseOperationLog(line);
                if (r != null) {
                    list.add(r);
                }
            }
        } catch (IOException e) {
            // 加载失败静默返回空集合；IO 输出统一收敛到 View 层
        }
        return list;
    }

    public static synchronized void saveOperationLogs(List<OperationLogRecord> list) {
        try (BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(OPERATION_LOG_FILE), StandardCharsets.UTF_8))) {
            if (list != null) {
                for (OperationLogRecord r : list) {
                    bw.write(formatOperationLog(r));
                    bw.newLine();
                }
            }
        } catch (IOException e) {
            // 保存失败静默；IO 输出统一收敛到 View 层
        }
    }

    private static String formatOperationLog(OperationLogRecord r) {
        String time = r.getOperateTime() == null ? "" : r.getOperateTime().format(FMT);
        return esc(r.getLogId()) + "," + esc(r.getUsername()) + "," + time + ","
                + esc(r.getMethodFullName()) + "," + esc(r.getOperationDesc()) + ","
                + esc(r.getParams()) + "," + esc(r.getResultInfo()) + "," + esc(r.getExceptionMsg());
    }

    private static OperationLogRecord parseOperationLog(String line) {
        String[] parts = line.split(",", 8);
        if (parts.length < 8) {
            return null;
        }
        try {
            OperationLogRecord r = new OperationLogRecord();
            r.setLogId(unesc(parts[0]));
            r.setUsername(unesc(parts[1]));
            String t = parts[2];
            r.setOperateTime((t == null || t.isEmpty()) ? null : LocalDateTime.parse(t, FMT));
            r.setMethodFullName(unesc(parts[3]));
            r.setOperationDesc(unesc(parts[4]));
            r.setParams(unesc(parts[5]));
            r.setResultInfo(unesc(parts[6]));
            r.setExceptionMsg(unesc(parts[7]));
            return r;
        } catch (Exception e) {
            return null;
        }
    }

    /** 逗号转义：写入前把半角逗号替换为占位符 &#44;，避免破坏 CSV 字段切分；全角逗号不受影响 */
    private static String esc(String s) {
        return s == null ? "" : s.replace(",", "&#44;");
    }

    /** 逗号还原：读取后把占位符还原为半角逗号（与 esc 互逆，不破坏原文中的全角逗号） */
    private static String unesc(String s) {
        return s == null ? "" : s.replace("&#44;", ",");
    }
}
