package com.xiaoju.basetech.entity;

import lombok.Builder;
import lombok.Data;

@Data
public class CodeCommitParam {
    private String  serviceName;
    private String idOrPath;
    private String branch;
    private String startTime;
    private String endTime;
    private Boolean igMerge = true;
}
