package utils;

import entity.CampusResource;
import entity.ReserveRecord;
import entity.ReserveStatus;
import entity.User;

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
            System.out.println("加载用户数据失败：" + e.getMessage());
        }
        return list;
    }

    public static void saveUsers(List<User> list) {
        try (BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(USER_FILE), StandardCharsets.UTF_8))) {
            if (list != null) {
                for (User u : list) {
                    bw.write(formatUser(u));
                    bw.newLine();
                }
            }
        } catch (IOException e) {
            System.out.println("保存用户数据失败：" + e.getMessage());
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
            System.out.println("加载资源数据失败：" + e.getMessage());
        }
        return list;
    }

    public static void saveResources(List<CampusResource> list) {
        try (BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(RESOURCE_FILE), StandardCharsets.UTF_8))) {
            if (list != null) {
                for (CampusResource r : list) {
                    bw.write(formatResource(r));
                    bw.newLine();
                }
            }
        } catch (IOException e) {
            System.out.println("保存资源数据失败：" + e.getMessage());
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
            System.out.println("加载预约数据失败：" + e.getMessage());
        }
        return list;
    }

    public static void saveReserveRecords(List<ReserveRecord> list) {
        try (BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(RESERVE_FILE), StandardCharsets.UTF_8))) {
            if (list != null) {
                for (ReserveRecord r : list) {
                    bw.write(formatReserveRecord(r));
                    bw.newLine();
                }
            }
        } catch (IOException e) {
            System.out.println("保存预约数据失败：" + e.getMessage());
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
}
