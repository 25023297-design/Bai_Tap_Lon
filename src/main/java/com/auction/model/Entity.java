package com.auction.model;

import java.util.UUID;

public abstract class Entity {
    private String id;
    public Entity(){
        this.id = UUID.randomUUID().toString().substring(0,8);
        //Khi tao doi tuong, ID duoc tu dong sinh ngau nhien tu UUID sau do cat lay 8 ky tu dau
    }
    public abstract String getInfo();
    public String getId() {return id;}
    public String toString() {return getInfo();}
}
