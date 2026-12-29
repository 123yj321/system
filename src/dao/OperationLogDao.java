package dao;

import entity.OperationLogRecord;

import java.util.List;

/**
 * 操作日志数据访问接口（依赖倒置：Service 面向接口，不感知文件存储）。
 */
public interface OperationLogDao {

    /** 获取内存中全部日志（启动时已从文件加载） */
    List<OperationLogRecord> findAll();

    /** 新增一条日志：同步存入内存集合并写入文件 */
    void add(OperationLogRecord record);

    /** 把内存集合全量持久化到 operation_log.txt */
    void save();
}
