package dao;

import common.BusinessException;
import common.util.ConfigUtil;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * JDBC 连接工具（V5.2 持久层多存储方案）。
 *
 * <p>纯 JDK java.sql 实现，编译期不依赖任何第三方驱动 jar：
 * 驱动类按配置中的全限定名动态加载（{@link Class#forName}），
 * 因此在未引入 MySQL 驱动时也能正常编译；运行时若驱动缺失或连接失败，
 * 由调用方捕获并降级为文件存储，保证程序不崩溃。
 *
 * <p>依赖的库表（storageType=db 时需提前创建，默认 file 模式不需要）：
 * <pre>
 * CREATE TABLE user(username VARCHAR(64) PRIMARY KEY, password VARCHAR(128), role VARCHAR(32), register_time DATETIME);
 * CREATE TABLE campus_resource(id VARCHAR(64) PRIMARY KEY, name VARCHAR(128), type VARCHAR(64), status VARCHAR(32), location VARCHAR(255), description VARCHAR(1024));
 * CREATE TABLE reserve_record(record_id VARCHAR(64) PRIMARY KEY, resource_id VARCHAR(64), applicant_username VARCHAR(64), apply_time DATETIME, reserve_start_time DATETIME, reserve_end_time DATETIME, status VARCHAR(32), remark VARCHAR(1024), reject_reason VARCHAR(1024), audit_time DATETIME);
 * CREATE TABLE operation_log(log_id VARCHAR(64) PRIMARY KEY, username VARCHAR(64), operate_time DATETIME, method_full_name VARCHAR(255), operation_desc VARCHAR(255), params TEXT, result_info TEXT, exception_msg VARCHAR(1024));
 * </pre>
 */
public final class DBUtil {

    private static volatile boolean driverChecked = false;
    private static volatile boolean driverAvailable = false;

    private DBUtil() {
    }

    /** 校验驱动是否可用（仅首次执行，结果缓存，避免每次连接都反射加载） */
    private static boolean ensureDriver() {
        if (driverChecked) {
            return driverAvailable;
        }
        synchronized (DBUtil.class) {
            if (driverChecked) {
                return driverAvailable;
            }
            try {
                Class.forName(ConfigUtil.getDbDriver());
                driverAvailable = true;
            } catch (ClassNotFoundException e) {
                driverAvailable = false;
            }
            driverChecked = true;
            return driverAvailable;
        }
    }

    /** 获取一个数据库连接；驱动缺失或连接失败抛 SQLException，由上层捕获并降级 */
    public static Connection getConnection() throws SQLException {
        if (!ensureDriver()) {
            throw new SQLException("数据库驱动未找到：" + ConfigUtil.getDbDriver());
        }
        return DriverManager.getConnection(ConfigUtil.getDbUrl(), ConfigUtil.getDbUser(), ConfigUtil.getDbPassword());
    }

    /** 工厂启动时探测连接是否可用；设置登录超时避免长时间阻塞主线程 */
    public static void testConnection() throws SQLException {
        DriverManager.setLoginTimeout(5);
        try (Connection conn = getConnection()) {
            // 连接成功即可，自动关闭
        }
    }

    /** 把底层 SQLException 包装为友好业务异常（屏蔽堆栈，仅输出中文提示） */
    public static BusinessException wrap(String action, SQLException e) {
        return new BusinessException("数据库" + action + "失败：" + e.getMessage());
    }
}
