package com.xiaoju.basetech.entity;

import lombok.Data;

import javax.validation.constraints.NotNull;
import java.util.Date;

@Data
public class CommitInfoDTO {
    private String projectName;
    @NotNull(message = "object_kind can not be null")
    private String objectKind;
    private String pathWithNamespace;
    @NotNull(message = "ref can not be null")
    private String ref;
    @NotNull(message = "user_name can not be null")
    private String userName;
    private String email;
    private String authorName;
    private String authorEmail;
    private String projectId;
    private String commitsId;
    private String commitsMessage;
    private Date commitsTimestamp;
    private Integer totalCommitsCount;
    private Date gmtCreated;
    private Date gmtModified;
}
