package com.xiaoju.basetech.service;

import com.xiaoju.basetech.BaseTest;
import com.xiaoju.basetech.entity.GetApiParam;
import com.xiaoju.basetech.service.impl.ExactTestServiceImpl;
import lombok.extern.log4j.Log4j2;
import org.junit.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

@Log4j2
public class ExactTestServiceImplTest extends BaseTest {
    @Autowired
    private ExactTestServiceImpl exactTestService;

    @Test
    public void getApiListTest(){
        String uuid = "testGetSubModuleFromDB2";
        String isCovered="1";
        List<String> list = exactTestService.getApiList(uuid,isCovered);
        log.info("this is list "+list);
    }

    @Test
    public void getApiByMethodTest(){
        String re = exactTestService.getApiByMethod("hcare-service","DhmpFollowupSchemeRpcService.getByTaskUuid(Long)");
        log.info("this is re" + re);
    }


    @Test
    public void getApiListByMethodTest(){
        String appName = "hcare-service";
        String serviceName= "SysOperationLogRpcService.addLog(SysOperationLogMessageDTO)";
        List<String> list = exactTestService.getApiListByMethod(appName,serviceName);
        log.info("this is list " + list);
    }

    @Test
    public void getApiMapTest(){
        GetApiParam getApiParam = new GetApiParam();
        getApiParam.setApplicationName("hcare-service");
        getApiParam.setJobRecordUuid("testGetSubModuleFromDB2");
        exactTestService.getApiMapList(getApiParam);
    }

}
