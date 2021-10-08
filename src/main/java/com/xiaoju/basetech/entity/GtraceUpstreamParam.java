package com.xiaoju.basetech.entity;

import lombok.Data;

@Data
public class GtraceUpstreamParam {
    private String appName;
    private String serviceName;
    private String startTime;
    private String endTime;
    private int pageNo = 0;
    private int pageSize = 10;
}
