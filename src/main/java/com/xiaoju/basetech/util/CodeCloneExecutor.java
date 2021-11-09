package com.xiaoju.basetech.util;

import com.xiaoju.basetech.dao.CoverageReportDao;
import com.xiaoju.basetech.dao.ServiceInfoDao;
import com.xiaoju.basetech.entity.CoverageReportEntity;
import com.xiaoju.basetech.entity.ErrorCode;
import com.xiaoju.basetech.entity.ResponseException;
import com.xiaoju.basetech.entity.ServiceInfoEntity;
import jodd.io.FileUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FilenameFilter;

import static com.xiaoju.basetech.util.Constants.CODE_ROOT;


/**
 * @description:
 * @author: charlynegaoweiwei
 * @time: 2020/4/28 4:52 下午
 */
@Slf4j
@Component
public class CodeCloneExecutor {

    @Autowired
    private GitHandler gitHandler;

    @Autowired
    private CoverageReportDao coverageReportDao;

    @Autowired
    private ServiceInfoDao serviceInfoDao;

    public void cloneCode(CoverageReportEntity coverageReport) {
        if (coverageReport.getType() == Constants.ReportType.DIFF.val() && coverageReport.getNowVersion().equals(coverageReport.getBaseVersion())) {
            coverageReport.setErrMsg("两个commitId一样，无增量代码");
            coverageReport.setRequestStatus(Constants.JobStatus.NODIFF.val());
            coverageReport.setReportUrl(Constants.NO_DIFFCODE_REPORT);
            throw new ResponseException("两个commitId一样，无增量代码");
        }
        String logFile = LocalIpUtils.getTomcatBaseUrl()+"logs/" + coverageReport.getUuid() + ".log";
        coverageReport.setLogFile(logFile);
        try {
            String uuid = coverageReport.getUuid();
            String nowLocalPath = CODE_ROOT + uuid + "/" + coverageReport.getNowVersion().replace("/", "_");

            coverageReport.setNowLocalPath(nowLocalPath);
            if (new File(CODE_ROOT + uuid + "/").exists()) {
                FileUtil.cleanDir(CODE_ROOT + uuid + "/");
            }
            String gitUrl = coverageReport.getGitUrl();
            log.info("uuid {}开始下载代码...", uuid);
            if(0!=gitHandler.cloneByToken(gitUrl,nowLocalPath,coverageReport.getNowVersion())){
                throw new ResponseException(coverageReport.getNowVersion());
            }
            //最后一次获取subModule
            //20211104注释掉此逻辑，逻辑不通用
//            if(coverageReport.getSubModule().equals("")){
//                String sb = getResPath(nowLocalPath,coverageReport.getServiceName());
//                if(!sb.equals("")){
//                    sb = sb.substring(nowLocalPath.length());
//                    coverageReport.setSubModule(sb);
//                    coverageReportDao.updateCoverageReportByReport(coverageReport);
////                    diff_service_info库建好后打开
//                    ServiceInfoEntity serviceInfoEntity = serviceInfoDao.queryServiceInfo(coverageReport.getServiceName());
//                    if(serviceInfoEntity != null){
//                        serviceInfoEntity.setSubModule(sb);
//                        serviceInfoDao.updateServiceInfo(serviceInfoEntity);
//                    }else{
//                        ServiceInfoEntity serviceInfoEntity1 = new ServiceInfoEntity();
//                        serviceInfoEntity1.setServiceName(coverageReport.getServiceName());
//                        serviceInfoEntity1.setSubModule(sb);
//                        serviceInfoDao.insertServiceInfo(serviceInfoEntity1);
//                    }
//                }
//            }
            if (coverageReport.getType() == Constants.ReportType.DIFF.val()) {
                String baseLocalPath = CODE_ROOT + uuid + "/" + coverageReport.getBaseVersion().replace("/", "_");
                coverageReport.setBaseLocalPath(baseLocalPath);
                if(0!= gitHandler.cloneByToken(gitUrl, baseLocalPath, coverageReport.getBaseVersion())){
                    throw new ResponseException(coverageReport.getBaseVersion());
                }
            }
            if(new File(nowLocalPath+"/pom.xml").exists()){
                //设置项目类型为maven
                coverageReport.setServiceType(1);
            }else{
                //设置项目类型为gradle
                coverageReport.setServiceType(2);
            }
            log.info("uuid {}完成下载代码...", uuid);
            //当前路径定位到包含submodule的路径
//            coverageReport.setNowLocalPath(nowLocalPath+coverageReport.getSubModule());
            coverageReport.setRequestStatus(Constants.JobStatus.CLONE_DONE.val());
        } catch (Exception e) {
            log.error("下载代码发生异常:{}", coverageReport.getUuid(), e.getMessage());
            coverageReport.setErrMsg("下载代码发生异常:" + e.getMessage());
            coverageReport.setRequestStatus(Constants.JobStatus.CLONE_FAIL.val());
        }
    }

    public void deleteDir(String filePath){
        try {
            // 删除下载的代码
            if (new File(filePath).exists()) {
                FileUtil.deleteDir(new File(filePath));
            }
            if (new File(filePath).exists()) {
                FileUtil.deleteDir(new File(filePath));
            }
            log.info("删除{}代码成功", filePath);
        }catch(Exception e){
            log.error("删除代码发生异常:{}",filePath, e);
        }
    }

    public  static String getResPath(String filePath , String fileName) {
        File file = new File(filePath);
        if(!file.exists()){
            return "";
        }
        String s = "";
        File[] list = file.listFiles();
        if(list!=null)
            for (File innerFilePath : list) {
                if(innerFilePath.isDirectory()){
                    if(fileName.contains(innerFilePath.toString().substring(innerFilePath.toString().lastIndexOf("/")+1))){
//                    if(innerFilePath.toString().endsWith(fileName)){
                        return innerFilePath.toString();
                    }
//                    else{
//                        s = getResPath(innerFilePath.toString(),fileName);
//                        if(!s.equals("")){
//                            return s;
//                        }
//                    }
                }
            }
        return s;
    }

}