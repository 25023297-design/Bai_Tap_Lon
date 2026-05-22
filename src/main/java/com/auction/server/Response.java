package com.auction.server;

import java.io.Serializable;

/**
 * Đối tượng response trả từ Server → Client qua ObjectStream.
 * success: true nếu xử lý thành công
 * data   : kết quả trả về (User, List<Auction>, Boolean, ...)
 * message: thông báo lỗi nếu có
 */
public class Response implements Serializable {
    private static final long serialVersionUID = 1L;

    private final boolean success;
    private final Object  data;
    private final String  message;

    public Response(boolean success, Object data, String message) {
        this.success = success;
        this.data    = data;
        this.message = message;
    }

    public static Response ok(Object data)           { return new Response(true,  data, null); }
    public static Response ok()                      { return new Response(true,  null, null); }
    public static Response fail(String message)      { return new Response(false, null, message); }

    public boolean isSuccess() { return success; }
    public Object  getData()   { return data; }
    public String  getMessage(){ return message; }
}
