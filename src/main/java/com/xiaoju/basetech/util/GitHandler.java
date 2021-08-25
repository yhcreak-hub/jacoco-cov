package com.xiaoju.basetech.util;

/**
 * @description:
 * @author: gaoweiwei_v
 * @time: 2019/6/20 4:28 PM
 */

import com.jayway.jsonpath.JsonPath;
import com.xiaoju.basetech.dao.ServiceInfoDao;
import com.xiaoju.basetech.entity.CommitUserEntity;
import com.xiaoju.basetech.entity.GitAuth;
import com.xiaoju.basetech.entity.GitLabEntity;
import com.xiaoju.basetech.entity.ServiceInfoEntity;
import org.eclipse.jgit.api.Git;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.lib.Ref;
import org.eclipse.jgit.lib.RepositoryCache;
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider;
import org.eclipse.jgit.util.FS;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.file.Paths;


@Component
public class GitHandler {
    static final Logger logger = LoggerFactory.getLogger(GitHandler.class);


    @Value(value = "${gitlab.token}")
    private String accessToken;

    @Value(value = "${ppms.url}")
    private String ppmsUrl;

    @Autowired
    private GitAuth gitAuth;

    @Autowired
    private GitLabEntity gitLabEntity;

    @Autowired
    private ServiceInfoDao serviceInfoDao;


    /**
     *
     * @param gitUrl
     * @param codePath
     * @param commitId
     * @return
     * @throws GitAPIException
     */
    public Git cloneRepository(String gitUrl, String codePath, String commitId) throws GitAPIException {
        Git git = Git.cloneRepository()
                .setURI(gitUrl)
                .setCredentialsProvider(new UsernamePasswordCredentialsProvider(gitAuth.getGitUserName(), gitAuth.getGitPassword()))
                .setDirectory(new File(codePath))
                .setBranch(commitId)
                .call();
        // 切换到指定commitId
        checkoutBranch(git, commitId);
        return git;
    }

    /**
     *
     * @param git
     * @param branch
     * @return
     */
    private static Ref checkoutBranch(Git git, String branch) {
        try {
            return git.checkout()
                    .setName(branch)
                    .call();
        } catch (GitAPIException e) {
            throw new IllegalStateException(e);
        }
    }

    public static boolean isValidGitRepository(String codePath) {
        Path folder = Paths.get(codePath);
        if (Files.exists(folder) && Files.isDirectory(folder)) {
            // If it has been at least initialized
            if (RepositoryCache.FileKey.isGitRepository(folder.toFile(), FS.DETECTED)) {
                // we are assuming that the clone worked at that time, caller should call hasAtLeastOneReference
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    /**
     * token方式下载代码
     * @param gitUrl
     * @param localPath
     * @param branch
     * @return
     * @throws Exception
     */
    public int cloneByToken(String gitUrl, String localPath, String branch) throws Exception {
        StringBuilder stringBuilder = new StringBuilder();
        if(gitUrl.startsWith("https")){
            stringBuilder.append("git clone -b ").append(branch).append(" https://").append(accessToken).append(gitUrl.replace("https://","@")).append(" ").append(localPath);
        }else if(gitUrl.startsWith("git@"))
            stringBuilder.append("git clone -b ").append(branch).append(" https://").append(accessToken).append(gitUrl.replace("git@","@").replace(":","/")).append(" ").append(localPath);
        System.out.println("stringBuilder is " + stringBuilder);
        return CmdExecutor.executeCmd(new String[]{stringBuilder.toString()},600000L);
    }

    /**
     * 根据应用名获取git全路径
     * @param serviceName
     * @return
     */
    public GitLabEntity  getGitLabInfo(String serviceName){
        String gitUrl = "";
          //diff_service_info建好后可以放开
        ServiceInfoEntity serviceInfoEntity = serviceInfoDao.queryServiceInfo(serviceName);
        if(null!=serviceInfoEntity && null !=serviceInfoEntity.getGitUrl()  && !serviceInfoEntity.getGitUrl().equals("")){
            gitUrl = serviceInfoEntity.getGitUrl();
        }else{
            if(null==serviceInfoEntity){
                serviceInfoEntity = new ServiceInfoEntity();
                serviceInfoEntity.setServiceName(serviceName);
                serviceInfoDao.insertServiceInfo(serviceInfoEntity);
            }
            String gitRes = HttpUtils.get(ppmsUrl + "/api/appsystem/fetchdetail"+"?query=" + serviceName + "&teamId=0");
            int count = JsonPath.read(gitRes,"$.data.count");
            for(int c=0; c <count ; c++){
                String sn = JsonPath.read(gitRes,"$.data.items["+c+"].applicationName").toString();
                if(serviceName.equals(sn)){
                    gitUrl = JsonPath.read(gitRes,"$.data.items["+c+"].gitUrl");
                    break;
                }
            }
            serviceInfoEntity.setGitUrl(gitUrl);
            serviceInfoDao.updateServiceInfo(serviceInfoEntity);
        }
        logger.info("git url is " + gitUrl);
        gitLabEntity.setGitSSHurl(gitUrl);
        String gitWithNamespace = gitUrl.substring(gitUrl.lastIndexOf(":")+1,gitUrl.lastIndexOf("."));
        gitLabEntity.setPathWithNamespace(gitWithNamespace);
        return gitLabEntity;
    }
}