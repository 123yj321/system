package dao;

import entity.OperationLogRecord;
import utils.FileUtil;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 操作日志数据访问实现：持有内存集合并负责文件持久化（operation_log.txt）。
 * 饿汉式单例：类加载时即读取一次磁盘历史日志，之后全局复用。
 */
public class OperationLogDaoImpl implements OperationLogDao {

    private static final OperationLogDao INSTANCE = new OperationLogDaoImpl();

    private final List<OperationLogRecord> logList;

    /** 私有构造，禁止外部 new；实例化时加载一次磁盘历史日志 */
    private OperationLogDaoImpl() {
        // V5.0 并发安全：异步日志多线程写入，内存集合改用 CopyOnWriteArrayList
        this.logList = new CopyOnWriteArrayList<>(FileUtil.loadOperationLogs());
    }

    public static OperationLogDao getInstance() {
        return INSTANCE;
    }

    @Override
    public List<OperationLogRecord> findAll() {
        return logList;
    }

    @Override
    public void add(OperationLogRecord record) {
        logList.add(record);
        save();
    }

    @Override
    public void save() {
        FileUtil.saveOperationLogs(logList);
    }
}
