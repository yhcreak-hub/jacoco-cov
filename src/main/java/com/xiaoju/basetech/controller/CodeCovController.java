package com.xiaoju.basetech.controller;


import com.xiaoju.basetech.entity.*;
import com.xiaoju.basetech.service.CodeCovService;
import com.xiaoju.basetech.util.LocalIpUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;

/**
 * @author initialize
 */
@RestController
@RequestMapping(value = "/cov")
public class CodeCovController {

    @Autowired
    private CodeCovService codeCovService;

    @Value(value = "${jacoco.token}")
    private String jacocoToken;

    Logger logger = LoggerFactory.getLogger(getClass());
    /**
     * 触发单元测试diff覆盖率
     *
     * @param unitCoverRequest
     * @return
     */
    @PostMapping(value = "/triggerUnitCover")
    public HttpResult<Boolean> triggerUnitCover(@RequestBody @Validated UnitCoverRequest unitCoverRequest) {
        logger.info(unitCoverRequest.toString());
        codeCovService.triggerUnitCov(unitCoverRequest);
        return HttpResult.success();
    }


    /**
     * 返回单元测试覆盖率报告或者任务执行状态
     *
     * @param uuid，触发时携带的UUID
     * @return coverStatus：-1、失败;1、成功；0、进行中
     */
    @GetMapping(value = "/getUnitCoverResult")
    @ResponseBody
    public HttpResult<CoverResult> getCoverResult(@RequestParam(value = "uuid") String uuid) {
        logger.info(uuid);
        return HttpResult.success(codeCovService.getCoverResult(uuid));
    }

    /**
     *
     * @param envCoverRequest
     * @return
     */
    @RequestMapping(value = "/triggerEnvCov", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    @ResponseBody
    public HttpResult<String> triggerEnvCov(HttpServletRequest request , @RequestBody EnvCoverRequest envCoverRequest){
        if(null==request.getHeader("token") || !jacocoToken.equals(request.getHeader("token").toLowerCase())){
            logger.warn("token wrong");
            return HttpResult.permissionForbidden();
        }
        logger.info(envCoverRequest.toString());
        codeCovService.triggerEnvCov(envCoverRequest);
        return HttpResult.success(LocalIpUtils.getTomcatBaseUrl()+"logs/" + envCoverRequest.getUuid() + ".log");
    }

    /**
     * 获取功能测试增量代码覆盖率
     *
     * @param uuid
     * @return
     */
    @RequestMapping(value = "/getEnvCoverResult", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    @ResponseBody
    public HttpResult<CoverResult> getEnvCoverResult(HttpServletRequest request ,@RequestParam(value = "uuid") String uuid) {
        if(null==request.getHeader("token") || !jacocoToken.equals(request.getHeader("token").toLowerCase())){
            return HttpResult.permissionForbidden();
        }
        logger.info(uuid);
        return HttpResult.success(codeCovService.getCoverResult(uuid));

    }

    /**
     * 手动获取env增量代码覆盖率，代码部署和覆盖率服务在同一机器上，可直接读取本机源码和本机class文件
     *
     * @return
     */
    @RequestMapping(value = "/getLocalCoverResult", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    @ResponseBody
    public HttpResult<CoverResult> getEnvLocalCoverResult(@RequestBody @Valid LocalHostRequestParam localHostRequestParam) {
        logger.info(localHostRequestParam.toString());
        return HttpResult.success(codeCovService.getLocalCoverResult(localHostRequestParam));

    }

    /**
     * 根据时间获取commit信息
     * @param request
     * @param codeCommitParam
     * @return
     */
    @RequestMapping(value = "/getCodeCommitsByTime", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    @ResponseBody
    public HttpResult<CommitResultEntity> getCodeCommitUsers(HttpServletRequest request , @RequestBody @Valid CodeCommitParam codeCommitParam) {
        if(null==request.getHeader("token") || !jacocoToken.equals(request.getHeader("token").toLowerCase())){
            return HttpResult.permissionForbidden();
        }
        logger.info(codeCommitParam.toString());
        return HttpResult.success(codeCovService.getCodeCommitsByTime(codeCommitParam));

    }

    /**
     * 根据分支获取commit信息
     * @param request
     * @param codeCommitParam
     * @return
     */
    @RequestMapping(value = "/getCodeCommitsByBranch", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    @ResponseBody
    public HttpResult<CommitResultEntity> getCodeCommitByBranch(HttpServletRequest request , @RequestBody @Valid CodeCommitParam codeCommitParam) {
        if(null==request.getHeader("token") || !jacocoToken.equals(request.getHeader("token").toLowerCase())){
            return HttpResult.permissionForbidden();
        }
        logger.info(codeCommitParam.toString());
        return HttpResult.success(codeCovService.getCodeCommitsByBranch(codeCommitParam));

    }

    /**
     * 接收webhook push events 数据接口
     * @param request
     * @param param
     * @return
     */
    @RequestMapping(value = "/collectGitCommitsInfo", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    @ResponseBody
    public HttpResult<Integer> collectGitCommitsInfo(HttpServletRequest request, @RequestBody @Valid String  param) {
        if(null==request.getHeader("X-Gitlab-Token") || !jacocoToken.equals(request.getHeader("X-Gitlab-Token").toLowerCase())){
            return HttpResult.permissionForbidden();
        }
        logger.info(param);
        return HttpResult.success(codeCovService.collectGitCommitsInfo(param));
    }

    /**
     * 根据服务和分支获取提交信息
     * @param request
     * @param serviceName
     * @param ref
     * @return
     */
    @RequestMapping(value = "/getCodeCommitsByRef", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    @ResponseBody
    public HttpResult<CommitResultEntity> getCodeCommitsByRef(HttpServletRequest request,  @Valid String serviceName, String  ref) {
        if(null==request.getHeader("token") || !jacocoToken.equals(request.getHeader("token").toLowerCase())){
            return HttpResult.permissionForbidden();
        }
        logger.info(serviceName,ref);
        return HttpResult.success(codeCovService.getCommitInfoByRef(serviceName,ref));
    }

}
