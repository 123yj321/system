package dao;

import entity.OperationLogRecord;
import utils.FileUtil;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 操作日志数据访问实现【文件版】（V5.2 持久层多存储方案）：
 * 持有内存集合并负责 operation_log.txt 持久化，行为与原 OperationLogDaoImpl 完全一致。
 */
public class FileOperationLogDao implements OperationLogDao {

    private static final OperationLogDao INSTANCE = new FileOperationLogDao();

    private final List<OperationLogRecord> logList;

    /** 私有构造，禁止外部 new；实例化时加载一次磁盘历史日志 */
    private FileOperationLogDao() {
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
