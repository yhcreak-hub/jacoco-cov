package com.xiaoju.basetech.service;

import com.xiaoju.basetech.BaseTest;
import com.xiaoju.basetech.entity.CovGetMethodByApiParam;
import com.xiaoju.basetech.entity.EnvCoverRequest;
import com.xiaoju.basetech.entity.GetApiParam;
import com.xiaoju.basetech.service.impl.ExactTestServiceImpl;
import lombok.extern.log4j.Log4j2;
import org.junit.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Log4j2
public class ExactTestServiceImplTest extends BaseTest {
    @Autowired
    private ExactTestServiceImpl exactTestService;

    @Test
    public void getApiListTest(){
        String uuid = "testGetSubModuleFromDB2";
        List<String> list = exactTestService.getApiList(uuid);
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

    /**
     * 通过执行接口自动化，关联自动化ID和已知应用的方法
     */
    @Test
    public void getMethodByApiTest(){
        EnvCoverRequest envCoverRequest = new EnvCoverRequest();
        envCoverRequest.setNowVersion("master");
        envCoverRequest.setType(1);
        envCoverRequest.setPort(9996);
        envCoverRequest.setAppId("1");
        envCoverRequest.setAddress("special-disease-web-qa1.dubbo.guahao-test.com");
        envCoverRequest.setServiceName("special-disease-web");
        Map<String, EnvCoverRequest> map = new HashMap<>();
        map.put("special-disease-web",envCoverRequest);
        CovGetMethodByApiParam param = new CovGetMethodByApiParam();
        param.setApiId(Arrays.asList("55960","55954"));
        param.setModel("1");
        param.setAppInfo(map);
        exactTestService.getMethodByApi(param);
    }

}
