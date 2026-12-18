package com.huohuohuo.forum.common;

import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 统一 API 响应结果
 */
@Data
@Accessors(chain = true) // 开启链式调用
public class Result<T> {
    private int code;       // 状态码
    private String message; // 提示信息
    private T data;         // 响应数据

    public static <T> Result<T> success(T data) {
        return new Result<T>().setCode(200).setMessage("操作成功").setData(data); // 链式组装成功结果
    }

    public static <T> Result<T> error(String message) {
        return new Result<T>().setCode(500).setMessage(message); // 链式组装错误结果
    }
}
