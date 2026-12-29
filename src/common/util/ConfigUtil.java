package common.util;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.Properties;

/**
 * 配置读取工具（V5.2 持久层多存储方案）。
 *
 * <p>读取项目根目录的 application.properties，解析 storageType 及数据库连接参数。
 * 容错降级：
 * <ul>
 *   <li>配置文件缺失 → storageType 默认 file；</li>
 *   <li>storageType 取值非法（非 file/db）→ 自动降级为 file，并输出一次提示；</li>
 *   <li>数据库参数缺失 → 返回空串，由 DB 连接阶段统一报错并降级。</li>
 * </ul>
 * 读取顺序：先尝试 classpath，再回退到工作目录下的 application.properties（与数据文件同目录约定）。
 */
public class ConfigUtil {

    private static final String CONFIG_FILE = "application.properties";

    private static final Properties PROPS = new Properties();

    static {
        load();
    }

    private ConfigUtil() {
    }

    private static void load() {
        // 1) 优先读取工作目录下的 application.properties：用户修改根目录配置即可即时生效（权威来源）
        File file = new File(CONFIG_FILE);
        if (file.exists()) {
            try (InputStream in = new FileInputStream(file)) {
                PROPS.load(in);
                return;
            } catch (Exception ignore) {
                // 读取失败回退到 classpath
            }
        }
        // 2) 兜底：classpath 中的 application.properties（IDE 可能把配置放到 classpath）
        try (InputStream in = ConfigUtil.class.getClassLoader().getResourceAsStream(CONFIG_FILE)) {
            if (in != null) {
                PROPS.load(in);
            }
        } catch (Exception ignore) {
            // 配置缺失/损坏：保持空属性，走默认值降级（storageType 默认 file）
        }
    }

    /** 存储类型：file / db；缺失或非法一律降级为 file */
    public static String getStorageType() {
        String value = PROPS.getProperty("storageType", "file");
        if (value == null) {
            return "file";
        }
        value = value.trim().toLowerCase();
        if (!"file".equals(value) && !"db".equals(value)) {
            System.err.println("[ConfigUtil] storageType 配置非法（" + value + "），已自动降级为 file 存储。");
            return "file";
        }
        return value;
    }

    public static String getDbDriver() {
        return PROPS.getProperty("db.driver", "com.mysql.cj.jdbc.Driver");
    }

    public static String getDbUrl() {
        return PROPS.getProperty("db.url", "");
    }

    public static String getDbUser() {
        return PROPS.getProperty("db.user", "");
    }

    public static String getDbPassword() {
        return PROPS.getProperty("db.password", "");
    }
}
