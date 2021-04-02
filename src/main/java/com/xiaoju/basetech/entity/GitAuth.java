package com.xiaoju.basetech.entity;

import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class GitAuth {

    private String gitUserName;
    private String gitPassword;
}
