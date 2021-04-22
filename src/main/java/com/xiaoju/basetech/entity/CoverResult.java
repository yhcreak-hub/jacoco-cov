package com.xiaoju.basetech.entity;

import lombok.Data;

import java.util.Date;

/**
 * @description:
 * @author: gaoweiwei_v
 * @time: 2019/9/23 10:16 AM
 */
@Data
public class CoverResult {

    /**
     * -1、失败;1、成功；0、进行中
     */
    private String uuid;
    private int coverStatus;
    private String type;
    public String reportUrl;
    private double lineCoverage;
    private double branchCoverage;
    private double cxtyCoverage;
    private double classCoverage;
    private double methodCoverage;
    private double insCoverage;
    private String errMsg;
    private String logFile;
    private Date gmtCreated;
    private Date gmtModified;

}