package com.xiaoju.basetech.entity;

import lombok.Data;
import org.springframework.stereotype.Component;

@Data
@Component
public class GitLabEntity {
    private String userName;

    private String gitAppName;

    private String gitSSHurl;

    private String gitlabToken;

    private String runnersToken;

    //1存在，0不存在
    private Integer hasCi;

    //应用Id
    private Integer appId;

    //分支名
    private String branchName;

    //
    private String message;

    //
    private String pathWithNamespace;
}
