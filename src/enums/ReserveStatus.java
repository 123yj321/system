package enums;

/**
 * 预约状态枚举（V3.0 预约核心业务 / V4.0 MVC 归入 Model-enums 层）
 * 仅定义状态，不包含业务逻辑。
 */
public enum ReserveStatus {
    PENDING("待审核"),
    PASS("已通过"),
    REJECT("已驳回"),
    CANCEL("已取消");

    private final String text;

    ReserveStatus(String text) {
        this.text = text;
    }

    public String getText() {
        return text;
    }
}
