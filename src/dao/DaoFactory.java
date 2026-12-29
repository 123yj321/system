package dao;

import common.util.ConfigUtil;

/**
 * DAO 简单工厂（V5.2 配置驱动多存储方案）。
 *
 * <p>根据 application.properties 的 storageType 动态生产【文件版】或【数据库版】DAO 实例：
 * <ul>
 *   <li>storageType=file → 返回 File*Dao 单例（默认，序列化文件存储）；</li>
 *   <li>storageType=db → 返回 DB*Dao 单例（JDBC MySQL）。</li>
 * </ul>
 *
 * <p>容错降级：当配置为 db 但数据库不可用（驱动缺失 / 连接失败）时，
 * 自动降级为文件存储并输出一次提示，保证原有业务功能不受影响、程序不崩溃。
 * Service 层只面向本工厂索取 DAO 抽象，不感知底层存储介质（依赖倒置 + 迪米特法则）。
 */
public class DaoFactory {

    /** 实际生效的存储介质：db 探测可用则为 true，否则一律降级为 false（文件存储） */
    private static final boolean USE_DB;

    static {
        boolean useDb = false;
        if ("db".equals(ConfigUtil.getStorageType())) {
            try {
                DBUtil.testConnection();
                useDb = true;
                System.out.println("[DaoFactory] 已启用数据库持久化（storageType=db）。");
            } catch (Exception e) {
                System.err.println("[DaoFactory] 数据库不可用（" + e.getMessage()
                        + "），已自动降级为文件存储，业务功能不受影响。");
                useDb = false;
            }
        }
        USE_DB = useDb;
    }

    /** 工厂类禁止实例化 */
    private DaoFactory() {
    }

    public static UserDao getUserDao() {
        return USE_DB ? DBUserDao.getInstance() : FileUserDao.getInstance();
    }

    public static ResourceDao getResourceDao() {
        return USE_DB ? DBResourceDao.getInstance() : FileResourceDao.getInstance();
    }

    public static ReserveDao getReserveDao() {
        return USE_DB ? DBReserveDao.getInstance() : FileReserveDao.getInstance();
    }

    public static OperationLogDao getOperationLogDao() {
        return USE_DB ? DBOperationLogDao.getInstance() : FileOperationLogDao.getInstance();
    }
}
