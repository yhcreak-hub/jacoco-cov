package com.xiaoju.basetech.entity;

import lombok.Data;

@Data
public class CommitUserEntity {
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
//
//    public String getName() {
//        return name;
//    }
//
//    public void setName(String name) {
//        this.name = name;
//    }
//
//    public int getLine() {
//        return line;
//    }
//
//    public void setLine(int line) {
//        this.line = line;
//    }
//
//    public int getCommitTimes() {
//        return commitTimes;
//    }
//
//    public void setCommitTimes(int commitTimes) {
//        this.commitTimes = commitTimes;
//    }
//
//    public String getAuthorEmail() {
//        return authorEmail;
//    }
//
//    public void setAuthorEmail(String authorEmail) {
//        this.authorEmail = authorEmail;
//    }
}
