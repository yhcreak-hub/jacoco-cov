package com.xiaoju.basetech.entity;

import lombok.Data;
import lombok.ToString;

/**
 * @description:
 * @author: charlynegaoweiwei
 * @time: 2020/4/26 7:52 PM
 */
@Data
@ToString(callSuper = true)
public class EnvCoverRequest extends CoverBaseRequest{

    private String address;
    private int port = 9996;
    private String gitUserName;
    private String gitPassword;
    private String sourceCode;
    private String apiId;
    private String appId;
    private String model;

}