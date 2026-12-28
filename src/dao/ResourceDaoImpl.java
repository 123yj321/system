package dao;

import entity.CampusResource;
import utils.FileUtil;

import java.util.List;

/**
 * 校园资源数据访问实现：持有内存集合并负责文件持久化。
 */
public class ResourceDaoImpl implements ResourceDao {

    // 饿汉式单例：类加载时即创建唯一实例，全局唯一且线程安全
    private static final ResourceDao INSTANCE = new ResourceDaoImpl();

    private final List<CampusResource> resourceList;

    /** 私有构造，禁止外部 new；实例化时加载一次磁盘数据 */
    private ResourceDaoImpl() {
        this.resourceList = FileUtil.loadResources();
    }

    public static ResourceDao getInstance() {
        return INSTANCE;
    }

    @Override
    public List<CampusResource> findAll() {
        return resourceList;
    }

    @Override
    public CampusResource findById(String id) {
        return resourceList.stream()
                .filter(r -> r.getId().equals(id))
                .findFirst()
                .orElse(null);
    }

    @Override
    public void add(CampusResource resource) {
        resourceList.add(resource);
        save();
    }

    @Override
    public void remove(CampusResource resource) {
        resourceList.remove(resource);
        save();
    }

    @Override
    public void save() {
        FileUtil.saveResources(resourceList);
    }

    @Override
    public String generateId() {
        int max = 0;
        for (CampusResource r : resourceList) {
            try {
                int n = Integer.parseInt(r.getId());
                if (n > max) {
                    max = n;
                }
            } catch (Exception ignored) {
            }
        }
        return String.valueOf(max + 1);
    }
}
