package dao;

/**
 * DAO 简单工厂：统一封装 DAO 实例的创建逻辑（对象创建与业务使用分离）。
 *
 * 当前生产【文件版】DAO 单例；后续任务可扩展【数据库版】工厂，
 * Service 层只需面向 DaoFactory 索取 DAO 抽象，无需感知底层存储介质变化
 * （依赖倒置铺垫 + 迪米特法则：调用端不关心实例如何创建）。
 */
public class DaoFactory {

    /** 工厂类禁止实例化 */
    private DaoFactory() {
    }

    public static UserDao getUserDao() {
        return UserDaoImpl.getInstance();
    }

    public static ResourceDao getResourceDao() {
        return ResourceDaoImpl.getInstance();
    }

    public static ReserveDao getReserveDao() {
        return ReserveDaoImpl.getInstance();
    }

    public static OperationLogDao getOperationLogDao() {
        return OperationLogDaoImpl.getInstance();
    }
}
