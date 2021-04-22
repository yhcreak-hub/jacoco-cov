package com.xiaoju.basetech.entity;

import lombok.Data;
import java.util.Date;

/**
 * @description:
 * @author: gaoweiwei_v
 * @time: 2019/11/27 1:57 PM
 */
@Data
public class DeployInfoEntity {
    private String uuid;
    private String address;
    private int port;
    private String codePath;
    private String childModules;
    private Date gmtCreated;
    private Date gmtModified;

//    public String getUuid() {
//        return uuid;
//    }
//
//    public void setUuid(String uuid) {
//        this.uuid = uuid;
//    }
//
//    public String getAddress() {
//        return address;
//    }
//
//    public void setAddress(String address) {
//        this.address = address;
//    }
//
//    public int getPort() {
//        return port;
//    }
//
//    public void setPort(int port) {
//        this.port = port;
//    }
//
//    public String getCodePath() {
//        return codePath;
//    }
//
//    public void setCodePath(String codePath) {
//        this.codePath = codePath;
//    }
//
//    public String getChildModules() {
//        return childModules;
//    }
//
//    public void setChildModules(String childModules) {
//        this.childModules = childModules;
//    }



    public DeployInfoEntity() {
    }
}