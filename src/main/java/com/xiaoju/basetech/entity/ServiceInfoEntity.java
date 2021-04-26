package com.xiaoju.basetech.entity;

import lombok.Data;

import java.util.Date;

/**
 * @description:
 * @author:
 * @time:
 */
@Data
public class ServiceInfoEntity {
    private String serviceName="";
    private String gitUrl="";
    private String subModule="";
    private String childModules="";
    private Date gmtCreated;
    private Date gmtModified;
    public ServiceInfoEntity() {
    }
}