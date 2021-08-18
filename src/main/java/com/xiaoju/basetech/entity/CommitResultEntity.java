package com.xiaoju.basetech.entity;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class CommitResultEntity {
    private int totalLine;
    private List<CommitUserEntity> commitUsers;
}
