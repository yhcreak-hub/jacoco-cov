package com.xiaoju.basetech.entity;

import lombok.Data;

import java.util.Map;

@Data
public class CommitResultEntity {
    private int totalLine;
    private Map<String,CommitUserEntity> commitUsers;
}
