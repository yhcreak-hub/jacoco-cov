package com.xiaoju.basetech.entity;

import lombok.Data;

import java.util.Date;

@Data
public class CovMethodEntity {
    private Integer pkId;
    private Integer methodId;
    private String methodName;
    private String className;
    private String appId;
    private String apiId;
    private Date gmtCreated;
    private Date gmtModified;
    private Integer gmtDeleted;
    private Integer isDeleted;
}
