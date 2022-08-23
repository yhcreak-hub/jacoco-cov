package com.xiaoju.basetech.controller;


import com.xiaoju.basetech.entity.CovGetMethodByApiParam;
import com.xiaoju.basetech.entity.GetApiParam;
import com.xiaoju.basetech.entity.HttpResult;
import com.xiaoju.basetech.service.CodeCovService;
import com.xiaoju.basetech.service.ExactTestService;
import com.xiaoju.basetech.util.LocalIpUtils;
import lombok.extern.log4j.Log4j2;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping(value = "/exact")
@Log4j2
public class ExactTestController {
    @Autowired
    private ExactTestService exactTestService;

    @Value(value = "${jacoco.token}")
    private String jacocoToken;

    @Autowired
    private CodeCovService codeCovService;

    Logger logger = LoggerFactory.getLogger(getClass());

    @PostMapping(value = "/getApiMapList2")
    public HttpResult<Map<String,List<String>>> getApiMapList(HttpServletRequest request , @RequestBody @Valid GetApiParam getApiParam){
        if(null==request.getHeader("token") || !jacocoToken.equals(request.getHeader("token").toLowerCase())){
            log.warn("token wrong");
            return HttpResult.permissionForbidden();
        }
        return HttpResult.success(exactTestService.getApiMapList(getApiParam));
    }

    @PostMapping(value = "/getApiMapList")
    public HttpResult<Map<String,List<String>>> getApiMapListFromDb(HttpServletRequest request , @RequestBody @Valid GetApiParam getApiParam){
        if(null==request.getHeader("token") || !jacocoToken.equals(request.getHeader("token").toLowerCase())){
            log.warn("token wrong");
            return HttpResult.permissionForbidden();
        }
        return HttpResult.success(exactTestService.getApiMapListFromDb(getApiParam));
    }
    //通过接口自动化或手动执行来统计api与application的method的对应关系
    public HttpResult<Map<String,Map<String, String>>> getMethodByApi(HttpServletRequest request , @RequestBody @Valid CovGetMethodByApiParam param){
        if(null==request.getHeader("token") || !jacocoToken.equals(request.getHeader("token").toLowerCase())){
            logger.warn("token wrong");
            return HttpResult.permissionForbidden();
        }
        logger.info(param.toString());
        return HttpResult.success(exactTestService.getMethodByApi(param));
    }
}
