package com.xiaoju.basetech.controller;


import com.xiaoju.basetech.entity.*;
import com.xiaoju.basetech.service.CodeCovService;
import com.xiaoju.basetech.util.LocalIpUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.util.Map;

/**
 * @author guojinqiong
 */
@RestController
@RequestMapping(value = "/cov")
public class CodeCovController {

    @Autowired
    private CodeCovService codeCovService;

    @Value(value = "${jacoco.token}")
    private String jacocoToken;

    /**
     * 触发单元测试diff覆盖率
     *
     * @param unitCoverRequest
     * @return
     */
    @PostMapping(value = "/triggerUnitCover")
    public HttpResult<Boolean> triggerUnitCover(@RequestBody @Validated UnitCoverRequest unitCoverRequest) {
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
            return HttpResult.permissionForbidden();
        }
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

        return HttpResult.success(codeCovService.getLocalCoverResult(localHostRequestParam));

    }

    /**
     * 获取commit信息
     *
     * @return
     */
    @RequestMapping(value = "/getCodeCommitsByTime", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    @ResponseBody
    public HttpResult<CommitResultEntity> getCodeCommitUsers(HttpServletRequest request , @RequestBody @Valid CodeCommitParam codeCommitParam) {
        if(null==request.getHeader("token") || !jacocoToken.equals(request.getHeader("token").toLowerCase())){
            return HttpResult.permissionForbidden();
        }
        return HttpResult.success(codeCovService.getCodeCommitsByTime(codeCommitParam));

    }

    @RequestMapping(value = "/getCodeCommitsByBranch", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    @ResponseBody
    public HttpResult<CommitResultEntity> getCodeCommitByBranch(HttpServletRequest request , @RequestBody @Valid CodeCommitParam codeCommitParam) {
        if(null==request.getHeader("token") || !jacocoToken.equals(request.getHeader("token").toLowerCase())){
            return HttpResult.permissionForbidden();
        }
        return HttpResult.success(codeCovService.getCodeCommitsByBranch(codeCommitParam));

    }

    @RequestMapping(value = "/collectGitCommitsInfo", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    @ResponseBody
    public HttpResult<Integer> collectGitCommitsInfo(HttpServletRequest request, @RequestBody @Valid String  param) {
        if(null==request.getHeader("X-Gitlab-Token") || !jacocoToken.equals(request.getHeader("X-Gitlab-Token").toLowerCase())){
            return HttpResult.permissionForbidden();
        }
        System.out.println("param  = " +param);
        return HttpResult.success(codeCovService.collectGitCommitsInfo(param));
    }

    @RequestMapping(value = "/getCodeCommitsByRef", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    @ResponseBody
    public HttpResult<CommitResultEntity> getCodeCommitsByRef(HttpServletRequest request,  @Valid String serviceName, String  ref) {
        if(null==request.getHeader("token") || !jacocoToken.equals(request.getHeader("token").toLowerCase())){
            return HttpResult.permissionForbidden();
        }
        System.out.println("ref  = " +ref);
        return HttpResult.success(codeCovService.getCommitInfoByRef(serviceName,ref));
    }

}
