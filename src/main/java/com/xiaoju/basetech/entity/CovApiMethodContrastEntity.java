package com.xiaoju.basetech.entity;

import lombok.Data;

import java.util.Date;

/**
 * @description:
 * @author:
 * @time: 2019/7/29 2:29 PM
 */

@Data
public class CovApiMethodContrastEntity {

    private String jobRecordUuid;
    private String applicationName;
    private String ref;
    private String apiCovered;
    private String methodCovered ;
    private String apiMissed ;
    private String methodMissed ;
    private String extra ;

    private Date gmtCreated;
    private Date gmtModified;
    private Date gmtDeleted;
    private int isDeleted;

}