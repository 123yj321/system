package dao;

import entity.ReserveRecord;

import java.util.List;

/**
 * 预约记录数据访问接口（数据访问层，只做文件读写 CRUD）
 */
public interface ReserveDao {

    List<ReserveRecord> findAll();

    ReserveRecord findById(String recordId);

    void add(ReserveRecord record);

    void save();

    String generateId();
}
