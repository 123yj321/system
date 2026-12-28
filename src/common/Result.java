package common;

/**
 * 统一返回结果封装类（V2.1 / V4.0 MVC 归入 Model-common 层）
 * 标准化所有业务方法的返回值：统一区分成功/失败、提示信息、返回数据。
 * 仅承担「封装操作结果、消息、数据」，不包含业务逻辑，不处理 IO 读写。
 *
 * @param <T> 业务返回数据类型
 */
public class Result<T> {

    private boolean success; // 本次操作是否成功
    private String msg;      // 业务提示信息（给用户看的中文信息）
    private T data;          // 业务返回数据；失败时为 null

    public Result() {
    }

    public Result(boolean success, String msg, T data) {
        this.success = success;
        this.msg = msg;
        this.data = data;
    }

    // 成功，携带返回数据
    public static <T> Result<T> success(T data) {
        return new Result<>(true, "操作成功", data);
    }

    // 成功，无返回数据，仅提示信息
    public static <T> Result<T> success(String msg) {
        return new Result<>(true, msg, null);
    }

    // 成功，自定义消息 + 数据
    public static <T> Result<T> success(String msg, T data) {
        return new Result<>(true, msg, data);
    }

    // 失败，携带错误信息
    public static <T> Result<T> fail(String msg) {
        return new Result<>(false, msg, null);
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }

    @Override
    public String toString() {
        return "Result{success=" + success + ", msg='" + msg + "', data=" + data + "}";
    }
}
