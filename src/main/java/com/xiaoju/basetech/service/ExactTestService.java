package com.xiaoju.basetech.service;

import com.xiaoju.basetech.entity.CovGetMethodByApiParam;
import com.xiaoju.basetech.entity.CovMethodDTO;
import com.xiaoju.basetech.entity.CoverageReportEntity;
import com.xiaoju.basetech.entity.GetApiParam;

import java.util.List;
import java.util.Map;

public interface ExactTestService {

    Map<String,List<String>>  getApiMapListFromDb(GetApiParam getApiParam);

    Map<String,List<String>>  getApiMapList(GetApiParam getApiParam);


    List<String> getApiList(String uuids);

    Map<String,Map<String,String>> getMethodByApi(CovGetMethodByApiParam param);

    List<Map<String,List<String>>> getMethodByXmlReport(CovMethodDTO covMethodDTO);
}
