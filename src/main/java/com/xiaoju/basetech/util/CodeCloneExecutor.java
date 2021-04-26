package com.xiaoju.basetech.util;

import com.xiaoju.basetech.entity.CoverageReportEntity;
import com.xiaoju.basetech.entity.ErrorCode;
import com.xiaoju.basetech.entity.ResponseException;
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
//            gitHandler.cloneRepository(gitUrl, nowLocalPath, coverageReport.getNowVersion());
            if(0!=gitHandler.cloneByToken(gitUrl,nowLocalPath,coverageReport.getNowVersion())){
                throw new ResponseException(coverageReport.getNowVersion());
            }
            if (coverageReport.getType() == Constants.ReportType.DIFF.val()) {
                String baseLocalPath = CODE_ROOT + uuid + "/" + coverageReport.getBaseVersion().replace("/", "_");
                coverageReport.setBaseLocalPath(baseLocalPath);
//                gitHandler.cloneRepository(gitUrl, baseLocalPath, coverageReport.getBaseVersion());
                if(0!= gitHandler.cloneByToken(gitUrl, baseLocalPath, coverageReport.getBaseVersion())){
                    throw new ResponseException(coverageReport.getBaseVersion());
                }
            }
            log.info("uuid {}完成下载代码...", uuid);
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

    public  String getResPath(String filePath , String fileName) {
        File file = new File(filePath);
        if(!file.exists()){
            return "";
        }
        File[] list = file.listFiles();
        if(list!=null)
            for (File innerFilePath : list) {
                if(innerFilePath.isDirectory()){
                    if(innerFilePath.toString().endsWith(fileName)){
                        return innerFilePath.toString();
                    }
                    getResPath(innerFilePath.toString(),fileName);
                }
            }
        return "";
    }

}