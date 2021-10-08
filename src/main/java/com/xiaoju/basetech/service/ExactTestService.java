package com.xiaoju.basetech.service;

import com.xiaoju.basetech.entity.GetApiParam;

import java.util.List;
import java.util.Map;

public interface ExactTestService {

    Map<String,List<String>>  getApi(GetApiParam getApiParam);

    List<String> getApiList(String uuids, String isCovered);

}
