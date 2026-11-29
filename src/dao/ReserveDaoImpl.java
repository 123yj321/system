package dao;

import entity.ReserveRecord;
import utils.FileUtil;

import java.util.List;

/**
 * 预约记录数据访问实现：持有内存集合并负责文件持久化。
 */
public class ReserveDaoImpl implements ReserveDao {

    private final List<ReserveRecord> reserveList;

    public ReserveDaoImpl() {
        this.reserveList = FileUtil.loadReserveRecords();
    }

    @Override
    public List<ReserveRecord> findAll() {
        return reserveList;
    }

    @Override
    public ReserveRecord findById(String recordId) {
        return reserveList.stream()
                .filter(r -> r.getRecordId().equals(recordId))
                .findFirst()
                .orElse(null);
    }

    @Override
    public void add(ReserveRecord record) {
        reserveList.add(record);
        save();
    }

    @Override
    public void save() {
        FileUtil.saveReserveRecords(reserveList);
    }

    @Override
    public String generateId() {
        int max = reserveList.stream()
                .mapToInt(r -> {
                    try {
                        return Integer.parseInt(r.getRecordId());
                    } catch (Exception e) {
                        return 0;
                    }
                })
                .max()
                .orElse(0);
        return String.valueOf(max + 1);
    }
}
