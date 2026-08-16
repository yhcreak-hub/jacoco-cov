package com.xiaoju.basetech.entity;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class CovGetMethodByApiParam {
    private List<String> apiId;
    //应用信息
    private Map<String,EnvCoverRequest> appInfo;
    //0:自动化，1：手动
    private String model;

}
