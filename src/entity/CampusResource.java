package entity;

/**
 * 校园资源实体类（V2.0 资源核心模块）
 * 仅用于承载资源数据，不包含任何业务逻辑（单一职责原则）。
 */
public class CampusResource {

    private String id;          // 资源唯一编号（全局唯一，不可重复）
    private String name;        // 资源名称
    private String type;        // 资源类型：教室 / 实验室 / 设备 / 场地
    private String status;      // 资源状态：AVAILABLE 可预约 / OCCUPIED 占用 / DISABLED 停用
    private String location;    // 位置描述
    private String description; // 资源简要描述（可选）

    public CampusResource() {
    }

    public CampusResource(String id, String name, String type, String status, String location, String description) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.status = status;
        this.location = location;
        this.description = description;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    @Override
    public String toString() {
        return "CampusResource{id='" + id + "', name='" + name + "', type='" + type
                + "', status='" + status + "', location='" + location + "', description='" + description + "'}";
    }
}
