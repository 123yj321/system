import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 文件操作工具类（V1.3 IO 文件持久化）
 * 统一封装用户数据文件的读写，业务代码不直接操作 IO 流（迪米特法则）。为了降低耦合
 * 存储格式：每行一个用户，字段以英文逗号分隔：username,password,role,registerTime
 */
public class FileUtil {

    private static final String USER_FILE = "user.txt";
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private FileUtil() {
    }

    /**
     * 读取用户数据文件，加载到内存集合。
     * 文件不存在或内容为空时返回空集合（首次运行场景）。
     */
    public static List<User> loadUsers() {
        List<User> list = new ArrayList<>();
        File file = new File(USER_FILE);
        if (!file.exists()) {
            return list;
        }
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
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

    /**
     * 将内存集合全量写入用户数据文件（覆盖写），文件不存在时自动创建。后面这个不能忘
     */
    public static void saveUsers(List<User> list) {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(USER_FILE))) {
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

    private static String safe(String s) {
        return s == null ? "" : s;
    }
}
