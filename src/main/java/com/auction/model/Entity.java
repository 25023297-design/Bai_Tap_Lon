package com.auction.model;

import java.util.UUID;
import java.io.Serializable;

public abstract class Entity implements Serializable {
    private String id;

    public Entity() {
        this.id = UUID.randomUUID().toString().substring(0, 8);
    }

    public abstract String getInfo();

    public String getId()          { return id; }
    /** Dùng khi restore từ DB để ghi đè UUID mới sinh. */
    public void setId(String id)   { this.id = id; }

    @Override
    public String toString() { return getInfo(); }
}
