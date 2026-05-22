package com.auction.server;

import java.io.Serializable;

/**
 * Đối tượng request gửi từ Client → Server qua ObjectStream.
 * action: tên hành động (LOGIN, REGISTER, GET_AUCTIONS, ...)
 * params: mảng tham số tương ứng
 */
public class Request implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String   action;
    private final Object[] params;

    public Request(String action, Object... params) {
        this.action = action;
        this.params = params;
    }

    public String   getAction() { return action; }
    public Object[] getParams() { return params; }
}
