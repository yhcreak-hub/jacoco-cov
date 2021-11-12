package com.xiaoju.basetech.service.impl;


import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.google.common.base.Preconditions;
import com.xiaoju.basetech.dao.CommitInfoDao;
import com.xiaoju.basetech.dao.CoverageReportDao;
import com.xiaoju.basetech.dao.DeployInfoDao;
import com.xiaoju.basetech.dao.ServiceInfoDao;
import com.xiaoju.basetech.entity.*;
import com.xiaoju.basetech.service.CodeCovService;
import com.xiaoju.basetech.service.ExactTestService;
import com.xiaoju.basetech.util.*;
import groovy.json.JsonToken;
import jodd.io.FileUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.beanutils.BeanUtils;
import org.gitlab4j.api.GitLabApi;
import org.gitlab4j.api.GitLabApiException;
import org.gitlab4j.api.RepositoryApi;
import org.gitlab4j.api.models.Application;
import org.gitlab4j.api.models.Branch;
import org.gitlab4j.api.models.Commit;
import org.gitlab4j.api.models.CommitRef;
import org.jacoco.core.tools.ExecFileLoader;
import org.joda.time.DateTime;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.text.SimpleDateFormat;
import java.util.*;

import static com.xiaoju.basetech.util.Constants.*;


/**
 * @description: 实现类
 * @author: didi
 */
@Slf4j
@Service
public class CodeCovServiceImpl implements CodeCovService {
    private static final String JACOCO_PATH = System.getProperty("user.home") + "/super-jacoco/org.jacoco.cli-1.0.2-SNAPSHOT-nodeps.jar";
    private static final String COV_PATH = System.getProperty("user.home") + "/super-jacoco/cover/";
    private static final String EXEC_PATH = System.getProperty("user.home") + "/super-jacoco/exec/";
    //普通命令超时时间是10分钟,600000L 143
    private static final Long CMD_TIMEOUT = 600000L;

    @Autowired
    private CoverageReportDao coverageReportDao;
    @Autowired
    private DeployInfoDao deployInfoDao;

    @Autowired
    private ServiceInfoDao serviceInfoDao;

    @Autowired
    private DiffMethodsCalculator diffMethodsCalculator;
    @Autowired
    private CodeCloneExecutor codeCloneExecutor;

    @Autowired
    private CodeCompilerExecutor codeCompilerExecutor;

    @Autowired
    private ReportCopyExecutor reportCopyExecutor;

    @Autowired
    private MavenModuleUtil mavenModuleUtil;

    @Autowired
    private UnitTester unitTester;

    @Autowired
    private ReportParser reportParser;

    @Autowired
    private GitHandler gitHandler;

    @Value(value = "${magic.getCoverageDetails}")
    private String magicGetCoverageDetails;

    @Autowired
    private CodeCovService codeCovService;

    @Autowired
    private CommitInfoDao commitInfoDao;

    @Autowired
    private ExactTestService exactTestService;

    @Value(value = "${gitlab.token}" )
    private String gitLabToken;

    @Value(value = "${gitlab.url}" )
    private String gitLabUrl;

    /**
     * 新增单元覆盖率增量覆盖率任务
     *
     * @param unitCoverRequest
     */
    @Override
    public void triggerUnitCov(UnitCoverRequest unitCoverRequest) {
        CoverageReportEntity history = coverageReportDao.queryCoverageReportByUuid(unitCoverRequest.getUuid());
        if (history != null) {
            throw new ResponseException(ErrorCode.FAIL, String.format("uuid:%s已经调用过，请勿重复触发！",
                    unitCoverRequest.getUuid()));
        }

        CoverageReportEntity coverageReport = new CoverageReportEntity();
        try {
            BeanUtils.copyProperties(coverageReport, unitCoverRequest);
        } catch (IllegalAccessException e) {
            e.printStackTrace();
        } catch (InvocationTargetException e) {
            e.printStackTrace();
        }
        coverageReport.setFrom(Constants.CoverageFrom.UNIT.val());
        coverageReport.setRequestStatus(Constants.JobStatus.INITIAL.val());
        if (StringUtils.isEmpty(coverageReport.getSubModule())) {
            coverageReport.setSubModule("");
        }
        coverageReportDao.insertCoverageReportById(coverageReport);
    }

    /**
     * 获取覆盖率结果
     *
     * @param uuid
     * @return
     */
    @Override
    public CoverResult getCoverResult(String uuid) {
        Preconditions.checkArgument(!StringUtils.isEmpty(uuid), "uuid不能为空");

        CoverageReportEntity coverageReport = coverageReportDao.queryCoverageReportByUuid(uuid);
        CoverResult result = new CoverResult();
        result.setUuid(uuid);
        if (coverageReport == null) {
            result.setCoverStatus(-1);
            result.setLineCoverage(-1);
            result.setBranchCoverage(-1);
            result.setInsCoverage(-1);
            result.setCxtyCoverage(-1);
            result.setClassCoverage(-1);
            result.setMethodCoverage(-1);
            result.setErrMsg("uuid对应的报告不存在");
            return result;
        }

        try {
            BeanUtils.copyProperties(result, coverageReport);
            String logFile = coverageReport.getLogFile().replace(LOG_PATH, LocalIpUtils.getTomcatBaseUrl());
            result.setLogFile(logFile);
            result.setCoverStatus(coverageReport.getRequestStatus());
            if (coverageReport.getRequestStatus() !=Constants.JobStatus.SUCCESS.val()) {
                result.setErrMsg(coverageReport.getErrMsg());
            }
            return result;

        } catch (Exception e) {
            throw new ResponseException(e.getMessage());
        }
    }


    /**
     * 计算覆盖率具体步骤
     *
     * @param coverageReport
     */
    @Override
    public void calculateUnitCover(CoverageReportEntity coverageReport) {
        long s = System.currentTimeMillis();
        log.info("{}计算覆盖率具体步骤...开始执行uuid={}", Thread.currentThread().getName(), coverageReport.getUuid());

        // 下载代码
        coverageReport.setRequestStatus(Constants.JobStatus.CLONING.val());
        coverageReportDao.updateCoverageReportByReport(coverageReport);
        codeCloneExecutor.cloneCode(coverageReport);
        // 更新状态
        coverageReportDao.updateCoverageReportByReport(coverageReport);
        if (coverageReport.getRequestStatus() != Constants.JobStatus.CLONE_DONE.val()) {
            log.info("{}计算覆盖率具体步骤...克隆失败uuid={}", Thread.currentThread().getName(), coverageReport.getUuid());
            return;
        }

        // 计算增量方法
        coverageReport.setRequestStatus(Constants.JobStatus.DIFF_METHODS_EXECUTING.val());
        coverageReportDao.updateCoverageReportByReport(coverageReport);
        diffMethodsCalculator.executeDiffMethods(coverageReport);
        coverageReportDao.updateCoverageReportByReport(coverageReport);
        if (coverageReport.getRequestStatus() != Constants.JobStatus.DIFF_METHOD_DONE.val()) {
            log.info("{}计算覆盖率具体步骤...计算增量方法uuid={}", Thread.currentThread().getName(), coverageReport.getUuid());
            return;
        }
        // 添加集成模块
        coverageReport.setRequestStatus(Constants.JobStatus.ADDMODULING.val());
        coverageReportDao.updateCoverageReportByReport(coverageReport);
        mavenModuleUtil.addMavenModule(coverageReport);
        coverageReportDao.updateCoverageReportByReport(coverageReport);
        if (coverageReport.getRequestStatus() != Constants.JobStatus.ADDMODULE_DONE.val()) {
            log.info("{}计算覆盖率具体步骤...添加集成模块失败uuid={}", Thread.currentThread().getName(), coverageReport.getUuid());
            return;
        }

        // 执行单元测试
        coverageReport.setRequestStatus(Constants.JobStatus.UNITTESTEXECUTING.val());
        coverageReportDao.updateCoverageReportByReport(coverageReport);
        unitTester.executeUnitTest(coverageReport);
        coverageReportDao.updateCoverageReportByReport(coverageReport);
        if (coverageReport.getRequestStatus() != Constants.JobStatus.UNITTEST_DONE.val()) {
            log.info("{}计算覆盖率具体步骤...单元测试失败uuid={}", Thread.currentThread().getName(), coverageReport.getUuid());
            return;
        }

        //分析覆盖率报告
        coverageReport.setRequestStatus(Constants.JobStatus.REPORTPARSING.val());
        coverageReportDao.updateCoverageReportByReport(coverageReport);
        reportParser.parseReport(coverageReport);
        coverageReportDao.updateCoverageReportByReport(coverageReport);
        if (coverageReport.getRequestStatus() != Constants.JobStatus.PARSEREPORT_DONE.val()) {
            log.info("{}计算覆盖率具体步骤...分析报告失败uuid={}", Thread.currentThread().getName(), coverageReport.getUuid());
            return;
        }

        //复制报告到指定目录
        coverageReport.setRequestStatus(Constants.JobStatus.REPORTCOPYING.val());
        coverageReportDao.updateCoverageReportByReport(coverageReport);
        reportCopyExecutor.copyReport(coverageReport);
        coverageReportDao.updateCoverageReportByReport(coverageReport);
        if (coverageReport.getRequestStatus() != Constants.JobStatus.COPYREPORT_DONE.val()) {
            log.info("{}计算覆盖率具体步骤...复制报告失败uuid={}", Thread.currentThread().getName(), coverageReport.getUuid());
            return;
        }
        try {
            coverageReport.setRequestStatus(Constants.JobStatus.SUCCESS.val());
            FileUtil.cleanDir(new File(coverageReport.getNowLocalPath()).getParent());
        } catch (IOException e) {
            log.error("uuid={}删除代码失败..", coverageReport.getUuid(), e);
            coverageReport.setRequestStatus(Constants.JobStatus.REMOVE_FILE_FAIL.val());
        }
        coverageReportDao.updateCoverageReportByReport(coverageReport);
        log.info("{}计算覆盖率具体步骤...执行完成，耗时{}ms", Thread.currentThread().getName(),
                System.currentTimeMillis() - s);
        return;

    }

    /**
     * 计算增量方法
     * @param coverageReport
     */
    @Override
    public void calculateDeployDiffMethods(CoverageReportEntity coverageReport) {
        // 计算增量方法
        coverageReport.setRequestStatus(Constants.JobStatus.DIFF_METHODS_EXECUTING.val());
        coverageReportDao.updateCoverageReportByReport(coverageReport);
        diffMethodsCalculator.executeDiffMethods(coverageReport);
        coverageReportDao.updateCoverageReportByReport(coverageReport);
    }

    /**
     * 下载代码并编译
     * @param coverageReport
     */
    @Override
    public void cloneAndCompileCode(CoverageReportEntity coverageReport) {
        // 下载代码
        coverageReport.setRequestStatus(Constants.JobStatus.CLONING.val());
        coverageReportDao.updateCoverageReportByReport(coverageReport);
        codeCloneExecutor.cloneCode(coverageReport);
        // 更新状态
        coverageReportDao.updateCoverageReportByReport(coverageReport);
        if (coverageReport.getRequestStatus() != Constants.JobStatus.CLONE_DONE.val()) {
            log.info("{}计算覆盖率具体步骤...克隆失败uuid={}", Thread.currentThread().getName(), coverageReport.getUuid());
            return;
        }
        //编译代码
        coverageReport.setRequestStatus(Constants.JobStatus.COMPILING.val());
        coverageReportDao.updateCoverageReportByReport(coverageReport);
        codeCompilerExecutor.compileCode(coverageReport);
        coverageReportDao.updateCoverageReportByReport(coverageReport);
        if (coverageReport.getRequestStatus() != JobStatus.COMPILE_DONE.val()) {
            log.info("{}计算覆盖率具体步骤...编译失败uuid={}", Thread.currentThread().getName(), coverageReport.getUuid());
            return;
        }
        DeployInfoEntity deployInfo = new DeployInfoEntity();
        deployInfo.setUuid(coverageReport.getUuid());
        deployInfo.setCodePath(coverageReport.getNowLocalPath());
        ArrayList<String> moduleList = new ArrayList<>();
        String pomPath = deployInfo.getCodePath() +coverageReport.getSubModule()+ "/pom.xml";
        if(coverageReport.getServiceType()==1){
            moduleList = MavenModuleUtil.getValidModules(pomPath);
        }else{
            pomPath = deployInfo.getCodePath() +coverageReport.getSubModule()+ "/settings.gradle";
            moduleList = MavenModuleUtil.getGradleModules(pomPath);
        }
        StringBuilder moduleNames = new StringBuilder("");
        for (String module : moduleList) {
            moduleNames.append(module + ",");
        }
        deployInfo.setChildModules(moduleNames.toString());
        int i = deployInfoDao.updateDeployInfo(deployInfo);
        if (i < 1) {
            log.info("{}计算覆盖率具体步骤...获取ChildModules失败uuid={}", Thread.currentThread().getName(), coverageReport.getUuid());
            return;
        }
    }

    /**
     * 触发覆盖率统计
     * @param envCoverRequest
     */

    @Override
    public void triggerEnvCov(EnvCoverRequest envCoverRequest) {
        log.info("入参:{}",envCoverRequest.toString());
        if(null==envCoverRequest.getUuid()||envCoverRequest.getUuid().equals("")){
            throw new ResponseException(ErrorCode.INVALID_PARAMETER.getCode(),ErrorCode.INVALID_PARAMETER.getMsg("uuid"));
        }
        if(null==envCoverRequest.getAddress()||envCoverRequest.getAddress().equals("")){
            log.error(envCoverRequest.getUuid()+"参数错误:address ");
            throw new ResponseException(ErrorCode.INVALID_PARAMETER.getCode(),ErrorCode.INVALID_PARAMETER.getMsg("address"));
        }
        if(null==envCoverRequest.getNowVersion()||envCoverRequest.getNowVersion().equals("")){
            log.error(envCoverRequest.getUuid()+"参数错误:nowVersion ");
            throw new ResponseException(ErrorCode.INVALID_PARAMETER.getCode(),ErrorCode.INVALID_PARAMETER.getMsg("nowVersion"));
        }
        if(!TelnetUtil.telnet(envCoverRequest.getAddress(),envCoverRequest.getPort(),2000)){
            log.error(envCoverRequest.getUuid()+"参数错误:address or port");
            throw new ResponseException(ErrorCode.INVALID_PARAMETER.getCode(),ErrorCode.INVALID_PARAMETER.getMsg("address 或 port"));
        }

        CoverageReportEntity coverageReport = new CoverageReportEntity();
        if (envCoverRequest.getBaseVersion().equals(envCoverRequest.getNowVersion()) && envCoverRequest.getType() == Constants.ReportType.DIFF.val()) {
            log.error(envCoverRequest.getUuid()+"参数错误:分支名相同，无增量覆盖率");
            throw new ResponseException(ErrorCode.INVALID_PARAMETER.getCode(),ErrorCode.INVALID_PARAMETER.getMsg("分支名相同，无增量覆盖率"));
        }
        //判断来源及是否需要定时任务
        if(null!=envCoverRequest.getSourceCode()){
            if(envCoverRequest.getSourceCode().toLowerCase().equals("enableschedule")){
                coverageReport.setFrom(CoverageFrom.ENV.val());
            }else if(envCoverRequest.getSourceCode().toLowerCase().equals("magic")){
                coverageReport.setFrom(CoverageFrom.MAGIC.val());
            }else
                coverageReport.setFrom(CoverageFrom.NoSchedule.val());
        }else
            coverageReport.setFrom(CoverageFrom.NoSchedule.val());
        coverageReport.setEnvType("");
        coverageReport.setUuid(envCoverRequest.getUuid());
        //判断传参是gitUrl 还是 serviceName，并获取git路径
        if(null!=envCoverRequest.getGitUrl() && !"".equals(envCoverRequest.getGitUrl())){
            coverageReport.setGitUrl(envCoverRequest.getGitUrl());
        }else if(null!=envCoverRequest.getServiceName() && !"".equals(envCoverRequest.getServiceName())){
            coverageReport.setGitUrl(gitHandler.getGitLabInfo(envCoverRequest.getServiceName()).getGitSSHurl());
            coverageReport.setServiceName(envCoverRequest.getServiceName());
        }else{
            log.error(envCoverRequest.getUuid()+"参数错误:gitUrl or serviceName");
            throw new ResponseException(ErrorCode.INVALID_PARAMETER.getCode(),ErrorCode.INVALID_PARAMETER.getMsg("gitUrl or serviceName"));
        }
        coverageReport.setNowVersion(envCoverRequest.getNowVersion());
        coverageReport.setType(envCoverRequest.getType());

        if (!StringUtils.isEmpty(envCoverRequest.getBaseVersion())) {
            coverageReport.setBaseVersion(envCoverRequest.getBaseVersion());
        }
        if (!StringUtils.isEmpty(envCoverRequest.getSubModule())) {
            coverageReport.setSubModule(envCoverRequest.getSubModule());
        }
        else {
            ServiceInfoEntity serviceInfoEntity = serviceInfoDao.queryServiceInfo(envCoverRequest.getServiceName());
            if(serviceInfoEntity !=null){
                //从数据库获取subModule
                coverageReport.setSubModule(serviceInfoDao.queryServiceInfo(envCoverRequest.getServiceName()).getSubModule());
            }
        }
        try {
            coverageReport.setRequestStatus(Constants.JobStatus.WAITING.val());
            coverageReportDao.insertCoverageReportById(coverageReport);
            deployInfoDao.insertDeployId(envCoverRequest.getUuid(), envCoverRequest.getAddress(), envCoverRequest.getPort());
            new Thread(() -> {
                //克隆代码
                cloneAndCompileCode(coverageReport);
                if (coverageReport.getRequestStatus() != Constants.JobStatus.COMPILE_DONE.val()) {
                    log.info("{}计算覆盖率具体步骤...编译失败uuid={}", Thread.currentThread().getName(), coverageReport.getUuid());
                    return;
                }
                if (coverageReport.getType() == Constants.ReportType.DIFF.val()) {
                    //计算增量代码文件
                    calculateDeployDiffMethods(coverageReport);
                    if (coverageReport.getRequestStatus() != Constants.JobStatus.DIFF_METHOD_DONE.val()) {
                        log.info("{}计算覆盖率具体步骤...计算增量代码失败，uuid={}", Thread.currentThread().getName(), coverageReport.getUuid());
                        return;
                    }
                }
                calculateEnvCov(coverageReport);
                //调用magic接口，返回覆盖率信息
                if(null != envCoverRequest.getSourceCode() &&envCoverRequest.getSourceCode().toLowerCase().equals("magic")){
                    HttpUtils.postJsonArray(magicGetCoverageDetails,codeCovService.getCoverResult(coverageReport.getUuid()));
                    return;
                }
                //不在触发覆盖率时调用，改为手动触发时调用
//                getApiMap(coverageReport);
            }).start();
        } catch (Exception e) {
            throw new ResponseException(envCoverRequest+": "+e.getMessage());
        }

    }

    public void getApiMap(CoverageReportEntity coverageReport){
        GetApiParam getApiParam = new GetApiParam();
        getApiParam.setApplicationName(coverageReport.getServiceName());
        getApiParam.setJobRecordUuid(coverageReport.getUuid());
        exactTestService.getApiMapList(getApiParam);
    }

    /**
     * 从项目机器上拉取功能测试的执行轨迹.exec文件，计算增量方法覆盖率
     *
     * @param coverageReport
     * @return
     */
    @Override
    public void calculateEnvCov(CoverageReportEntity coverageReport) {
        String logFile = coverageReport.getLogFile().replace(LocalIpUtils.getTomcatBaseUrl() + "logs/", LOG_PATH);
        String uuid = coverageReport.getUuid();
        DeployInfoEntity deployInfoEntity = deployInfoDao.queryDeployId(uuid);
        String execPath = EXEC_PATH+uuid;
        String reportName = "ManualDiffCoverage";
        if (coverageReport.getType() == 1) {
            reportName = "ManualCoverage";
        }
        try {
            int exitCode = CmdExecutor.executeCmd(new String[]{"cd " + coverageReport.getNowLocalPath() + "&&java -jar " +
                    JACOCO_PATH + " dump --address " + deployInfoEntity.getAddress() + " --port " +
                    deployInfoEntity.getPort() + " --destfile "+execPath+"/newjacoco.exec"}, CMD_TIMEOUT);

            if (exitCode == 0) {
                //判断是否有上个版本的jacoco.exec文件，有则与新的合并
                if(new File(execPath+"/jacoco.exec").exists()){
                    int eCode = CmdExecutor.executeCmd(new String[]{"java -jar "+ JACOCO_PATH + " merge "+execPath+"/newjacoco.exec "+execPath+"/jacoco.exec --destfile  "+execPath+"/newjacoco.exec"},CMD_TIMEOUT);
                }
                //修改newjacoco.exec 为jacoco.exec，后面的需求调用
                int e2Code = CmdExecutor.executeCmd(new String[]{"cd " + execPath + "&&mv newjacoco.exec jacoco.exec"},CMD_TIMEOUT);

                CmdExecutor.executeCmd(new String[]{"rm -rf " + REPORT_PATH + uuid}, CMD_TIMEOUT);
                String subModulePath = deployInfoEntity.getCodePath()+coverageReport.getSubModule();
                String[] moduleList = deployInfoEntity.getChildModules().split(",");
                StringBuilder builder = new StringBuilder("java -jar " + JACOCO_PATH + " report " + execPath + "/jacoco.exec ");
                //gradle 构建目录 target -> build
                String buildPath="target";
                if(coverageReport.getServiceType()==2){
                    buildPath="build";
                }
                // 单模块的时候没有moduleList
                if (moduleList.length == 0) {
                    builder.append("--sourcefiles ./src/main/java/ ");
                    builder.append("--classfiles ./"+buildPath+"/classes/com/ ");
                } else {
                    // 多模块
                    for (String module : moduleList) {
                        if(""!=module) {
                            if(new File(subModulePath+"/" +module +"/src/main/java/").exists()){
                                builder.append("--sourcefiles ./" + module + "/src/main/java/ ");
                            }else if(new File(subModulePath+"/" +module +"service/src/main/java/").exists()){
                                builder.append("--sourcefiles ./" + module + "service/src/main/java/ ");
                            }else{
                                builder.append("--sourcefiles ./" + module + " ");
                            }
                            if(new File(subModulePath+"/" +module +"/"+buildPath+"/classes/").exists()){
                                if(new File(subModulePath+"/" +module +"/"+buildPath+"/classes/com").exists()){
                                    builder.append("--classfiles ./" + module + "/"+buildPath+"/classes/com/ ");

                                }else if(new File(subModulePath+"/" +module +"/"+buildPath+"/classes/java").exists()){
                                    builder.append("--classfiles ./" + module + "/"+buildPath+"/classes/java/ ");
                                }else
                                    builder.append("--classfiles ./" + module + "/"+buildPath+"/classes/ ");
                            }else if(new File(subModulePath+"/" +module +"service/"+buildPath+"/classes/").exists()){
                                if(new File(subModulePath+"/" +module +"service/"+buildPath+"/classes/com/").exists()){
                                    builder.append("--classfiles ./" + module + "service/"+buildPath+"/classes/com/ ");

                                }else if(new File(subModulePath+"/" +module +"service/"+buildPath+"/classes/java").exists()){
                                    builder.append("--classfiles ./" + module + "service/"+buildPath+"/classes/java/ ");
                                }
                                else{
                                    builder.append("--classfiles ./" + module + "service/"+buildPath+"/classes/ ");
                                }
                            }else{
                                builder.append("--classfiles ./" + module + " ");
                            }
                        }
                    }
                }
                if (!StringUtils.isEmpty(coverageReport.getDiffMethod())) {
                    builder.append("--diffFile " + coverageReport.getDiffMethod());

                }
                builder.append(" --html ./jacocoreport/ --encoding utf-8 --name " + reportName );
                builder.append(" --xml ./xmlreport.xml ");
                builder.append(" --csv ./csvreport.csv" + ">>" + logFile);

                int covExitCode = CmdExecutor.executeCmd(new String[]{"cd " +subModulePath + "&&" + builder.toString()}, CMD_TIMEOUT);
                File reportFile = new File(subModulePath + "/jacocoreport/index.html");
                if (covExitCode == 0 && reportFile.exists()) {
                    try {
                        // 解析并获取覆盖率
                        Document doc = Jsoup.parse(reportFile.getAbsoluteFile(), "UTF-8", "");
                        Elements bars = doc.getElementById("coveragetable").getElementsByTag("tfoot").first().getElementsByClass("bar");
                        Elements lineCtr1 = doc.getElementById("coveragetable").getElementsByTag("tfoot").first().getElementsByClass("ctr1");
                        Elements lineCtr2 = doc.getElementById("coveragetable").getElementsByTag("tfoot").first().getElementsByClass("ctr2");
                        double lineCoverage = 100;
                        double cxtyCoverage = 100;
                        double classCoverage = 100;
                        double methodCoverage = 100;
                        double branchCoverage = 100;
                        double insCoverage = 100;
                        // 以上这里初始化都换成了1
                        if (doc != null && bars != null) {
                            float lineNumerator = Float.valueOf(lineCtr1.get(1).text().replace(",", ""));
                            float lineDenominator = Float.valueOf(lineCtr2.get(3).text().replace(",", ""));
                            lineCoverage = (lineDenominator - lineNumerator) / lineDenominator * 100;
                            float cxtyNumerator = Float.valueOf(lineCtr1.get(0).text().replace(",", ""));
                            float cxtyDenominator = Float.valueOf(lineCtr2.get(2).text().replace(",", ""));
                            cxtyCoverage = (cxtyDenominator - cxtyNumerator) / cxtyDenominator * 100;
                            float classNumerator = Float.valueOf(lineCtr1.get(3).text().replace(",", ""));
                            float classDenominator = Float.valueOf(lineCtr2.get(5).text().replace(",", ""));
                            classCoverage = (classDenominator - classNumerator) / classDenominator * 100;
                            float methodNumerator = Float.valueOf(lineCtr1.get(2).text().replace(",", ""));
                            float methodDenominator = Float.valueOf(lineCtr2.get(4).text().replace(",", ""));
                            methodCoverage = (methodDenominator - methodNumerator) / methodDenominator * 100;
                            String[] branch = bars.get(1).text().split(" of ");
                            float branchNumerator = Float.valueOf(branch[0].replace(",", ""));
                            float branchDenominator = Float.valueOf(branch[1].replace(",", ""));
                            if (branchDenominator > 0.0) {
                                branchCoverage = (branchDenominator - branchNumerator) / branchDenominator * 100;
                            }
                            String[] ins = bars.get(0).text().split(" of ");
                            float insNumerator = Float.valueOf(ins[0].replace(",", ""));
                            float insDenominator = Float.valueOf(ins[1].replace(",", ""));
                            if (insDenominator > 0.0) {
                                insCoverage = (insDenominator - insNumerator) / insDenominator * 100;
                            }
                        }
                        // 复制report报告
                        String[] cppCmd = new String[]{"cp -rf " + reportFile.getParent() + " " + REPORT_PATH + uuid + "/"};
                        CmdExecutor.executeCmd(cppCmd, CMD_TIMEOUT);
                        coverageReport.setReportUrl(LocalIpUtils.getTomcatBaseUrl() + uuid + "/index.html");
                        coverageReport.setRequestStatus(Constants.JobStatus.SUCCESS.val());
                        coverageReport.setLineCoverage(lineCoverage);
                        coverageReport.setBranchCoverage(branchCoverage);
                        coverageReport.setCxtyCoverage(cxtyCoverage);
                        coverageReport.setClassCoverage(classCoverage);
                        coverageReport.setMethodCoverage(methodCoverage);
                        coverageReport.setInsCoverage(insCoverage);
                        return;
                    } catch (Exception e) {
                        coverageReport.setRequestStatus(Constants.JobStatus.ENVREPORT_FAIL.val());
                        coverageReport.setErrMsg("解析jacoco报告失败");
                        log.error("uuid={}", coverageReport.getUuid(), e.getMessage());
                    }
                } else {
                    coverageReport.setRequestStatus(Constants.JobStatus.ENVREPORT_FAIL.val());
                    // 可能不同子项目存在同一类名
                    int littleExitCode = 0;
                    ArrayList<String> childReportList = new ArrayList<>();
                    for (String module : moduleList) {
                        if(""!=module) {
                            StringBuilder buildertmp = new StringBuilder("java -jar " + JACOCO_PATH + " report "+execPath+"/jacoco.exec");
                            if(new File(subModulePath+"/" +module +"/src/main/java/").exists()){
                                builder.append("--sourcefiles ./" + module + "/src/main/java/ ");
                            }else if(new File(subModulePath+"/" +module +"service/src/main/java/").exists()){
                                builder.append("--sourcefiles ./" + module + "service/src/main/java/ ");
                            }else{
                                builder.append("--sourcefiles ./" + module + " ");
                            }
                            if(new File(subModulePath+"/" +module +"/"+buildPath+"/classes/com/ ").exists()){
                                builder.append("--classfiles ./" + module + "/"+buildPath+"/classes/com/ ");
                            }else if(new File(subModulePath+"/" +module +"service/"+buildPath+"/classes/com/ ").exists()){
                                builder.append("--classfiles ./" + module + "service/"+buildPath+"/classes/com/ ");
                            }else{
                                builder.append("--classfiles ./" + module + " ");
                            }
                            if (!StringUtils.isEmpty(coverageReport.getDiffMethod())) {
                                builder.append("--diffFile " + coverageReport.getDiffMethod());
                            }
                            buildertmp.append(" --html jacocoreport/" + module + " --encoding utf-8 --name " + reportName + ">>" + logFile);
                            if (CmdExecutor.executeCmd(new String[]{"cd " + subModulePath + "&&" + buildertmp.toString()}, CMD_TIMEOUT) == 0) {
                                childReportList.add(subModulePath + "/jacocoreport/" + module + "/index.html");
                            }
                        }
                    }
                        // 合并
                        CmdExecutor.executeCmd(new String[]{"cd " + subModulePath + "&&cp -rf jacocoreport " + REPORT_PATH + uuid + "/"}, CMD_TIMEOUT);
                        Integer[] result = MergeReportHtml.mergeHtml(childReportList, REPORT_PATH + uuid + "/index.html");

                        if (result[0] > 0) {
                            coverageReport.setReportUrl(LocalIpUtils.getTomcatBaseUrl() + uuid + "/index.html");
                            coverageReport.setRequestStatus(Constants.JobStatus.SUCCESS.val());
                            CmdExecutor.executeCmd(new String[]{"cp -r " + JACOCO_RESOURE_PATH + " " + REPORT_PATH + uuid}, CMD_TIMEOUT);
                            coverageReport.setLineCoverage(Double.valueOf(result[2]));
                            coverageReport.setBranchCoverage(Double.valueOf(result[1]));
                            coverageReport.setCxtyCoverage(Double.valueOf(result[3]));
                            coverageReport.setClassCoverage(Double.valueOf(result[4]));
                            coverageReport.setMethodCoverage(Double.valueOf(result[5]));
                            coverageReport.setInsCoverage(Double.valueOf(result[6]));
                            return;
                        } else {
                            coverageReport.setRequestStatus(Constants.JobStatus.ENVREPORT_FAIL.val());
                            coverageReport.setErrMsg("生成jacoco报告失败 ");
                        }
                }
            } else {
                coverageReport.setErrMsg("获取jacoco.exec文件执行失败，请检查address and port");
                coverageReport.setRequestStatus(Constants.JobStatus.ENVREPORT_FAIL.val());
                log.error("uuid={}", uuid, coverageReport.getErrMsg());
                throw  new  ResponseException("获取jacoco.exec文件执行失败，请检查address and port");
            }
        } catch (java.util.concurrent.TimeoutException e) {
            log.error("uuid={}获取超时，请检查address and port", uuid);
        } catch (Exception e) {
            coverageReport.setRequestStatus(Constants.JobStatus.ENVREPORT_FAIL.val());
            coverageReport.setErrMsg("获取jacoco.exec文件执行失败，请检查address and port");
            log.error("uuid={}获取jacoco.exec文件执行失败，请检查address and port", uuid, e);
            log.error("uuid={}", coverageReport.getUuid(), coverageReport.getErrMsg());
        } finally {
            coverageReportDao.updateCoverageReportByReport(coverageReport);
        }
    }

    @Override
    public CoverResult getLocalCoverResult(LocalHostRequestParam localHostRequestParam) {
        //path 处理
        localHostRequestParam.setBasePath(localHostRequestParam.getBasePath().endsWith("/") ? localHostRequestParam.getBasePath() : (localHostRequestParam.getBasePath() + "/"));
        localHostRequestParam.setNowPath(localHostRequestParam.getNowPath().endsWith("/") ? localHostRequestParam.getNowPath() : (localHostRequestParam.getNowPath() + "/"));
        //1、计算增量代码
        String diffFiles = diffMethodsCalculator.executeDiffMethodsForEnv(localHostRequestParam.getBasePath(), localHostRequestParam.getNowPath(), localHostRequestParam.getBaseVersion(), localHostRequestParam.getNowVersion());
        CoverResult result = new CoverResult();
        if (diffFiles == null) {
            result.setCoverStatus(-1);
            result.setLineCoverage(-1);
            result.setBranchCoverage(-1);
            result.setErrMsg("未检测到增量代码");
            return result;
        }
        //2、拉取jacoco.exec文件并解析
        if (StringUtils.isEmpty(localHostRequestParam.getAddress())) {
            localHostRequestParam.setAddress("127.0.0.1");
        }
        CoverResult coverResult = pullExecFile(localHostRequestParam, diffFiles, localHostRequestParam.getSubModule());
        //3、tomcat整合
        //todo
        return coverResult;
    }


    /**
     * 根据时间获取代码提交信息
     * @param codeCommitParam
     * @return
     */
    @Override
    public CommitResultEntity getCodeCommitsByTime(CodeCommitParam codeCommitParam) {
        if(null == codeCommitParam.getServiceName() ){
            throw new ResponseException(ErrorCode.INVALID_PARAMETER.getCode(),ErrorCode.INVALID_PARAMETER.getMsg("serviceName wrong"));
        }
        if(null == codeCommitParam.getBranch() ){
            throw new ResponseException(ErrorCode.INVALID_PARAMETER.getCode(),ErrorCode.INVALID_PARAMETER.getMsg("branch wrong"));
        }
        if(null == codeCommitParam.getStartTime() ){
            throw new ResponseException(ErrorCode.INVALID_PARAMETER.getCode(),ErrorCode.INVALID_PARAMETER.getMsg("startTime wrong"));
        }
        if(null == codeCommitParam.getEndTime() ){
            throw new ResponseException(ErrorCode.INVALID_PARAMETER.getCode(),ErrorCode.INVALID_PARAMETER.getMsg("endTime wrong"));
        }
        Set<String> username= new HashSet<>();
        Map<String, CommitUserEntity> map = new HashMap<>();
        CommitResultEntity commitResultEntity = new CommitResultEntity();
        int totalLine = 0;
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String token = gitLabToken.substring(gitLabToken.lastIndexOf(":")+1);
        try{
            GitLabApi gitLabApi = new GitLabApi(gitLabUrl,token);
            //起止时间
            Date start = sdf.parse(codeCommitParam.getStartTime());
            Date end = sdf.parse(codeCommitParam.getEndTime());
            String idOrPath = "";
            if(null!=codeCommitParam.getServiceName() && !"".equals(codeCommitParam.getServiceName())){
                idOrPath = gitHandler.getGitLabInfo(codeCommitParam.getServiceName()).getPathWithNamespace();
            }else{
                log.error("参数错误:serviceName");
                throw new ResponseException(ErrorCode.INVALID_PARAMETER.getCode(),ErrorCode.INVALID_PARAMETER.getMsg("serviceName"));
            }
            List<Commit> commits = gitLabApi.getCommitsApi().getCommits(codeCommitParam.getIdOrPath(), codeCommitParam.getBranch(), start, end);
            if(null == commits){
                    System.out.println("commits is null");
                    return null;
                }
                for (Commit commit : commits) {
                    CommitUserEntity user = null;
                    if (!username.contains(commit.getAuthorName())){
                        user = new CommitUserEntity();
                        user.setName(commit.getAuthorName());
                        user.setAuthorEmail(commit.getAuthorEmail());
                        user.setLine(0);
                        user.setCommitTimes(0);
                        map.put(commit.getAuthorName(),user);
                        username.add(commit.getAuthorName());
                    }else {
                        user = map.get(commit.getAuthorName());
                    }
                    System.out.print(commit.getAuthorName()+sdf.format(commit.getCommittedDate()));
                    commit = gitLabApi.getCommitsApi().getCommit(codeCommitParam.getIdOrPath(), commit.getShortId());
                    if(codeCommitParam.getIgMerge() && commit.getTitle().toLowerCase().contains("merge")){
                        continue;
                    }
                    totalLine+=commit.getStats().getTotal();
                    user.setLine(user.getLine()+commit.getStats().getTotal());
                    user.setCommitTimes(user.getCommitTimes()+1);
                    System.out.println("变更行数:"+commit.getStats().getTotal()+",累计变更行数："+user.getLine()+",累计提交次数："+user.getCommitTimes());
                }
                System.out.println(map);
            List<CommitUserEntity> commitUserEntities = FormUtils.mapToList(map);
            commitResultEntity.setCommitUsers(commitUserEntities);
            commitResultEntity.setTotalLine(totalLine);
        }catch(Exception e){
            System.out.println(e);
        }
        return commitResultEntity;
    }

    /**
     * 根据分支获取代码提交信息
     * @param codeCommitParam
     * @return
     */
    @Override
    public CommitResultEntity getCodeCommitsByBranch(CodeCommitParam codeCommitParam){
        String branch = codeCommitParam.getBranch();
        Boolean ignoreMerge = codeCommitParam.getIgMerge();
        Set<String> username = new HashSet<>();
        Map<String, CommitUserEntity> map = new HashMap<>();
        int totalLine = 0;
        String token = gitLabToken.substring(gitLabToken.lastIndexOf(":")+1);
        CommitResultEntity commitResultEntity = new CommitResultEntity();
        int commitCount = 0;
        try{
            String projectIdOrPath = "";
            if(null!=codeCommitParam.getServiceName() && !"".equals(codeCommitParam.getServiceName())){
                projectIdOrPath = gitHandler.getGitLabInfo(codeCommitParam.getServiceName()).getPathWithNamespace();
            }else{
                log.error("参数错误:serviceName");
                throw new ResponseException(ErrorCode.INVALID_PARAMETER.getCode(),ErrorCode.INVALID_PARAMETER.getMsg("serviceName"));
            }
            GitLabApi gitLabApi = new GitLabApi(gitLabUrl,token);
            RepositoryApi repositoryApi = new RepositoryApi(gitLabApi);
            Commit baseCommit = repositoryApi.getBranch(projectIdOrPath,branch).getCommit();
            Commit commit = gitLabApi.getCommitsApi().getCommit(projectIdOrPath,baseCommit.getShortId());
            while(true){
                List<CommitRef> commitRefs = gitLabApi.getCommitsApi().getCommitRefs(projectIdOrPath,commit.getShortId());
                Boolean haveBranch = false;
                for(CommitRef commitRef : commitRefs){
                    if(commitRef.getName().equals(branch)){
                        haveBranch = true;
                    }
                    if(commitRef.getName().equals("master")){
                        haveBranch = false;
                        break;
                    }
                }
                if(haveBranch){
                    CommitUserEntity user = null;
                    if (!username.contains(commit.getAuthorName())){
                        user = new CommitUserEntity();
                        user.setName(commit.getAuthorName());
                        user.setLine(0);
                        user.setCommitTimes(0);
                        map.put(commit.getAuthorName(),user);
                        username.add(commit.getAuthorName());
                    }else {
                        user = map.get(commit.getAuthorName());
                    }
                    commitCount++;
//                    commit = gitLabApi.getCommitsApi().getCommit(projectIdOrPath, commit.getShortId());
                    if(ignoreMerge && commit.getTitle().toLowerCase().contains("merge")){
                        if(commit.getParentIds().size()!=0){
                            commit = gitLabApi.getCommitsApi().getCommit(projectIdOrPath,commit.getParentIds().get(0));
                        }
                        continue;
                    }
                    totalLine+=commit.getStats().getTotal();
                    user.setLine(user.getLine()+commit.getStats().getTotal());
                    user.setCommitTimes(user.getCommitTimes()+1);
                    System.out.println("变更行数:"+commit.getStats().getTotal()+",累计变更行数："+user.getLine()+",累计提交次数："+user.getCommitTimes());
                    if(commit.getParentIds().size()!=0){
                        commit = gitLabApi.getCommitsApi().getCommit(projectIdOrPath,commit.getParentIds().get(0));
                    }
                }else
                    break;
            }
            System.out.println("commitCounts = "+commitCount);
            System.out.println(map);
            List<CommitUserEntity> commitUserEntities = FormUtils.mapToList(map);
            commitResultEntity.setCommitUsers(commitUserEntities);
            commitResultEntity.setTotalLine(totalLine);
        } catch (GitLabApiException e) {
            e.printStackTrace();
        }
        return commitResultEntity;
    }

    /**
     * 收集git webhook push info
     * @param commitString
     * @return
     */
    @Override
    public int collectGitCommitsInfo(String commitString){
        JSONObject jString = JsonUtils.toJsonObject(commitString);
        CommitInfoDTO commitInfoDTO = new CommitInfoDTO();
        try {
            commitInfoDTO.setObjectKind(jString.getString("object_kind"));
            commitInfoDTO.setUserName(jString.getString("user_username"));
            commitInfoDTO.setEmail(jString.getString("email"));
            commitInfoDTO.setPathWithNamespace(JsonUtils.toJsonObject(jString.getString("project")).getString("path_with_namespace"));
            String ref = jString.getString("ref");
            commitInfoDTO.setRef(ref.substring(ref.lastIndexOf("/") + 1));
            commitInfoDTO.setProjectId(jString.getString("project_id"));
            commitInfoDTO.setTotalCommitsCount(Integer.parseInt(jString.getString("total_commits_count")));
            JSONObject project = JsonUtils.toJsonObject(jString.getString("project"));
            String projectName = project.getString("name");
            //收集commits信息
            JSONArray commits = JsonUtils.toJsonArray(jString.getString("commits"));
            JSONObject commit0 = JsonUtils.toJsonObject(commits.get(0).toString());
            JSONObject author = JsonUtils.toJsonObject(commit0.getString("author"));
            String authorName = author.getString("name");
            String authorEmail = author.getString("email");
            StringBuffer commitsId = new StringBuffer();
            StringBuffer messages = new StringBuffer();
            commitsId.append(commit0.getString("id").substring(0,8));
            messages.append(commit0.get("message"));
//            for(int i=1;i<commits.size();i++){
//                JSONObject commit = JsonUtils.toJsonObject(commits.get(i).toString());
//                commitsId.append(","+commit.getString("id").substring(0,8));
//                messages.append(","+commit.getString("message"));
//            }
            commitInfoDTO.setProjectName(projectName);
            commitInfoDTO.setAuthorName(authorName);
            commitInfoDTO.setAuthorEmail(authorEmail);
            commitInfoDTO.setCommitsId(commitsId.toString());
            commitInfoDTO.setCommitsMessage(messages.toString());
            commitInfoDTO.setCommitsTimestamp(new Date());
        }catch(Exception e ){
            System.out.println(e);
        }
        return commitInfoDao.insertCommitInfo(commitInfoDTO);
    }


    /**
     * 根据应用及分支获取DB中代码提交信息
     * @param projectName
     * @param ref
     * @return
     */
    public CommitResultEntity getCommitInfoByRef(String projectName,String ref){
        List<CommitInfoDTO> commitInfoDTOS = commitInfoDao.queryCommitInfo(projectName,ref);
        CodeCommitParam codeCommitParam = new CodeCommitParam();
        codeCommitParam.setBranch(ref);
        codeCommitParam.setServiceName(projectName);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        codeCommitParam.setIdOrPath(commitInfoDTOS.get(0).getProjectId());
        codeCommitParam.setStartTime(sdf.format(TimeUtils.getMinuteDate(commitInfoDTOS.get(0).getGmtCreated(),-3)));
        codeCommitParam.setEndTime(sdf.format(TimeUtils.getMinuteDate(commitInfoDTOS.get(commitInfoDTOS.size()-1).getGmtCreated(),3)));
        return getCodeCommitsByTime(codeCommitParam);


//        Set<String> username= new HashSet<>();
//        Map<String, CommitUserEntity> map = new HashMap<>();
//        int totalLine=0;
//        for(CommitInfoDTO commitInfoDTO : commitInfoDTOS){
//            CommitUserEntity user = null;
//            String userName = commitInfoDTO.getUserName();
//            if (!username.contains(userName)){
//                user = new CommitUserEntity();
//                user.setName(userName);
//                user.setAuthorEmail(commitInfoDTO.getAuthorEmail());
//                user.setLine(0);
//                user.setCommitTimes(0);
//                map.put(userName,user);
//                username.add(userName);
//            }else {
//                user = map.get(userName);
//            }
//            totalLine+=commitInfoDTO.getTotalCommitsCount();
//            user.setLine(user.getLine()+commitInfoDTO.getTotalCommitsCount());
//            user.setCommitTimes(user.getCommitTimes()+1);
//            System.out.println("变更行数:"+commitInfoDTO.getTotalCommitsCount()+",累计变更行数："+user.getLine()+",累计提交次数："+user.getCommitTimes());
//        }
//        List<CommitUserEntity> commitUserEntities = FormUtils.mapToList(map);
//        commitResultEntity.setTotalLine(totalLine);
//        commitResultEntity.setCommitUsers(commitUserEntities);
//        return commitResultEntity;
    }

    /**
     * 拉取jacoco文件并转换为报告
     * @param localHostRequestParam
     * @param diffFiles
     * @param subModule
     * @return
     */
    private CoverResult pullExecFile(LocalHostRequestParam localHostRequestParam, String diffFiles, String subModule) {
        String reportName = "ManualDiffCoverage";
        localHostRequestParam.setClassFilePath(localHostRequestParam.getClassFilePath().endsWith("/") ? localHostRequestParam.getClassFilePath() : (localHostRequestParam.getClassFilePath() + "/"));
        CoverResult coverResult = new CoverResult();
        try {
            int exitCode = CmdExecutor.executeCmd(new String[]{"cd " + localHostRequestParam.getNowPath() + "&&java -jar " +
                    JACOCO_PATH + " dump --address " + localHostRequestParam.getAddress() + " --port " +
                    localHostRequestParam.getPort() + " --destfile  ./jacoco.exec"}, CMD_TIMEOUT);

            if (exitCode == 0) {
                //todo 删除原有报告
                // CmdExecutor.executeCmd(new String[]{"rm -rf " + REPORT_PATH + coverageReport.getUuid()}, CMD_TIMEOUT);

                StringBuilder builder = new StringBuilder("java -jar " + JACOCO_PATH + " report " + localHostRequestParam.getNowPath() + "jacoco.exec ");
                // 单模块的时候没有moduleList
                if (subModule.isEmpty()) {
                    builder.append("--sourcefiles ./src/main/java/ ");
                    builder.append("--classfiles ./target/classes/com/ ");
                } else {
                    // 多模块

                    builder.append("--sourcefiles ./" + subModule + "/src/main/java/ ");
                    builder.append("--classfiles ./" + subModule + "/target/classes/com/ ");

                }
                if (!StringUtils.isEmpty(diffFiles)) {
                    builder.append("--diffFile " + diffFiles);

                }
                builder.append(" --html ./jacocoreport/ --encoding utf-8 --name " + reportName);
                log.info("builder={}", builder);
                int covExitCode = CmdExecutor.executeCmd(new String[]{"cd " + localHostRequestParam.getNowPath() + "&&" + builder.toString()}, CMD_TIMEOUT);
                File reportFile = new File(localHostRequestParam.getNowPath() + "jacocoreport/index.html");

                if (covExitCode == 0 && reportFile.exists()) {
                    try {
                        // 解析并获取覆盖率
                        log.info("开始解析html元素");
                        Document doc = Jsoup.parse(reportFile.getAbsoluteFile(), "UTF-8", "");
                        Elements bars = doc.getElementById("coveragetable").getElementsByTag("tfoot").first().getElementsByClass("bar");
                        Elements lineCtr1 = doc.getElementById("coveragetable").getElementsByTag("tfoot").first().getElementsByClass("ctr1");
                        Elements lineCtr2 = doc.getElementById("coveragetable").getElementsByTag("tfoot").first().getElementsByClass("ctr2");
                        double lineCoverage = 100;
                        double branchCoverage = 100;
                        // 以上这里初始化都换成了1
                        if (doc != null && bars != null) {
                            float lineNumerator = Float.valueOf(lineCtr1.get(1).text().replace(",", ""));
                            float lineDenominator = Float.valueOf(lineCtr2.get(3).text().replace(",", ""));
                            log.info("lineNumerator={},lineDenominator={}", lineNumerator, lineDenominator);
                            lineCoverage = (lineDenominator - lineNumerator) / lineDenominator * 100;
                            String[] branch = bars.get(1).text().split(" of ");
                            float branchNumerator = Float.valueOf(branch[0].replace(",", ""));
                            float branchDenominator = Float.valueOf(branch[1].replace(",", ""));
                            log.info("branchNumerator={},branchDenominator={}", branchNumerator, branchDenominator);
                            if (branchDenominator > 0.0) {
                                branchCoverage = (branchDenominator - branchNumerator) / branchDenominator * 100;
                            }

                        }
                        coverResult.setCoverStatus(200);
                        coverResult.setLineCoverage(lineCoverage);
                        coverResult.setBranchCoverage(branchCoverage);
                        coverResult.setReportUrl(localHostRequestParam.getNowPath() + "jacocoreport/index.html");
                        return coverResult;
                        // todo 复制report报告

                    } catch (RuntimeException e) {
                        log.error("解析jacoco报告失败，msg={}", e.getMessage());
                        throw new RuntimeException("解析jacoco报告失败，msg=" + e.getMessage());
                    }
                } else {
                    // 可能不同子项目存在同一类名
                    int littleExitCode = 0;
                    ArrayList<String> childReportList = new ArrayList<>();

                    StringBuilder buildertmp = new StringBuilder("java -jar " + JACOCO_PATH + " report ./jacoco.exec");
                    buildertmp.append(" --sourcefiles ./" + subModule + "/src/main/java/");
                    buildertmp.append(" --classfiles ./" + subModule + "/target/classes/com/");
                    if (!StringUtils.isEmpty(diffFiles)) {
                        builder.append("--diffFile " + diffFiles);
                    }
                    buildertmp.append(" --html jacocoreport/" + subModule + " --encoding utf-8 --name " + reportName);
                    littleExitCode += CmdExecutor.executeCmd(new String[]{"cd " + localHostRequestParam.getNowPath() + "&&" + buildertmp.toString()}, CMD_TIMEOUT);
                    if (littleExitCode == 0) {
                        childReportList.add(localHostRequestParam.getNowPath() + "/jacocoreport/" + subModule + "/index.html");
                    }

                    if (littleExitCode == 0) {
                        // 合并
                        //todo 报告地址
                        CmdExecutor.executeCmd(new String[]{"cd " + localHostRequestParam.getNowPath() + "&&cp -rf jacocoreport " + COV_PATH + localHostRequestParam.getUuid() + "/"}, CMD_TIMEOUT);
                        Integer[] result = MergeReportHtml.mergeHtml(childReportList, COV_PATH + localHostRequestParam.getUuid() + "/index.html");

                        if (result[0] > 0) {
                            //todo 清理
                            coverResult.setCoverStatus(200);
                            coverResult.setLineCoverage(Double.valueOf(result[2]));
                            coverResult.setBranchCoverage(Double.valueOf(result[1]));
                            coverResult.setReportUrl(COV_PATH + localHostRequestParam.getUuid() + "/jacocoreport/index.html");
                            return coverResult;
                        } else {
                            coverResult.setCoverStatus(-1);
                            coverResult.setErrMsg("拉取执行文件失败");
                            return coverResult;
                        }
                    } else {
                        // 生成报告错误
                        coverResult.setCoverStatus(-1);
                        coverResult.setErrMsg("拉取执行文件失败");
                        return coverResult;
                    }
                }
            } else {
                coverResult.setCoverStatus(-1);
                coverResult.setErrMsg("拉取执行文件失败");
                log.error("获取jacoco.exec 文件失败，uuid={}", localHostRequestParam.getUuid());
                return coverResult;
            }
        } catch (java.util.concurrent.TimeoutException e) {
            log.error("获取jacoco.exec 文件失败，uuid={}获取超时", localHostRequestParam.getUuid());
            throw new ResponseException(e.getMessage());
        } catch (Exception e) {
            log.error("uuid={}获取jacoco.exec 文件发生未知错误", localHostRequestParam.getUuid(), e);
            throw new RuntimeException(e.getMessage());
        }
    }

    /**
     * 合并exec文件
     * @param ExecFiles
     * @param NewFileName
     */
    private void mergeExec(List<String> ExecFiles, String NewFileName) {
        ExecFileLoader execFileLoader = new ExecFileLoader();
        try {
            for (String ExecFile : ExecFiles) {
                execFileLoader.load(new File(ExecFile));
            }
        } catch (Exception e) {
            log.error("ExecFiles 合并失败 errorMessege is {}", e.fillInStackTrace());
        }
        try {
            execFileLoader.save(new File(NewFileName), false);
        } catch (Exception e) {
            log.error("ExecFiles 保存失败 errorMessege is {}", e.fillInStackTrace());
        }
    }
}
