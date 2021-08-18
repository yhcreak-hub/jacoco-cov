package com.xiaoju.basetech.entity;

import lombok.Data;

import java.util.List;

@Data
public class CommitInfoEntity {
    private int totalLine;
    private List<CommitInfoDTO> commitInfoDTOS;
}
