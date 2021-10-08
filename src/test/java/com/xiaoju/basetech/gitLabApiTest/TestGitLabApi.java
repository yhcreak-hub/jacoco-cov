package com.xiaoju.basetech.gitLabApiTest;

import com.xiaoju.basetech.BaseTest;
import org.gitlab4j.api.GitLabApi;
import org.gitlab4j.api.RepositoryApi;
import org.gitlab4j.api.models.Commit;
import org.gitlab4j.api.models.Member;
import org.junit.Test;

import java.text.SimpleDateFormat;
import java.util.*;

public class TestGitLabApi extends BaseTest {

    @Test
    public void test(){
        String idOrPath="7215";
        String branch="20210723_feature_srcd_c_V1.0";
        String startTime="2021-7-23 00:00:00";
        String endTime="2021-7-24 00:00:00";
        Set<String> username= new HashSet<>();
        Map<String, User> map = new HashMap<>();
//        CommitResultEntity commitResultEntity = new CommitResultEntity();
        int totalLine = 0;
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
//        String token = gitLabToken.substring(gitLabToken.lastIndexOf(":")+1);
        try{
            GitLabApi gitLabApi = new GitLabApi("https://git.guahao-inc.com","WX6fbcKLrsrN7ZXJ1bcY");
            RepositoryApi repositoryApi = new RepositoryApi(gitLabApi);
            //起止时间
            Date start = sdf.parse(startTime);
            Date end = sdf.parse(endTime);
            List<Member> members = gitLabApi.getProjectApi().getMembers(idOrPath);

            List<Commit> commits = gitLabApi.getCommitsApi().getCommits(idOrPath,branch, start, end);

            for (Commit commit : commits) {
                User user = null;
                if (!username.contains(commit.getAuthorName())){
                    user = new User();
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
                commit = gitLabApi.getCommitsApi().getCommit(idOrPath, commit.getShortId());
//                if(codeCommitParam.getIgMerge() && commit.getTitle().toLowerCase().contains("merge")){
//                    continue;
//                }
                totalLine+=commit.getStats().getTotal();
                user.setLine(user.getLine()+commit.getStats().getTotal());
                user.setCommitTimes(user.getCommitTimes()+1);
                System.out.println("变更行数:"+commit.getStats().getTotal()+",累计变更行数："+user.getLine()+",累计提交次数："+user.getCommitTimes());
            }
            System.out.println(map);
        }catch(Exception e){
            System.out.println(e);
        }
    }
}

class User {
    private String name;
    private int line;
    private int commitTimes;
    private String authorEmail;

    @Override
    public String toString() {
        return "CommitUserEntity{" +
                "name='" + name + '\'' +
                ", line=" + line +
                ", commitTimes=" + commitTimes +
                ", authorEmail=" + authorEmail +
                '}';
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getLine() {
        return line;
    }

    public void setLine(int line) {
        this.line = line;
    }

    public int getCommitTimes() {
        return commitTimes;
    }

    public void setCommitTimes(int commitTimes) {
        this.commitTimes = commitTimes;
    }

    public String getAuthorEmail() {
        return authorEmail;
    }

    public void setAuthorEmail(String authorEmail) {
        this.authorEmail = authorEmail;
    }
}
