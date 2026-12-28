import controller.ResourceController;
import controller.UserController;
import view.MainView;

/**
 * 系统主入口（V4.0 MVC）。
 * 职责：启动时加载 DAO 数据（触发单例初始化）、初始化内置数据，然后启动视图 MainView。
 * 调用链路：MainView → Controller → Service → Dao。
 */
public class SystemMain {

    public static void main(String[] args) {
        // 触发 DAO 单例加载磁盘数据：Controller 构造时经 Service 单例 → DaoFactory 装配 DAO，
        // DAO 单例在类加载时读取一次文件，之后全局复用。
        UserController userController = new UserController();
        ResourceController resourceController = new ResourceController();

        // 首次运行初始化内置数据
        userController.initDefaultData();
        resourceController.initDefaultData();

        // 启动主视图
        new MainView().start();
    }
}
