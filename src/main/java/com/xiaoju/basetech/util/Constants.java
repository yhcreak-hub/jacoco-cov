package com.xiaoju.basetech.util;


/**
 * @description:任务状态描述
 * @author: charlynegaoweiwei
 * @time: 2020/4/27 11:04 AM
 */
public class Constants {

    public static final String CODE_ROOT = System.getProperty("user.home")+"/super-jacoco/clonecode/";
    public static final String LOG_PATH = System.getProperty("user.home")+"/super-jacoco/report/logs/";
    public static final String REPORT_PATH = System.getProperty("user.home")+"/super-jacoco/report/";
    public static final String NO_DIFFCODE_REPORT = LocalIpUtils.getTomcatBaseUrl() + "nodiffcode.html";
    public static final String JACOCO_RESOURE_PATH = System.getProperty("user.home")+"/super-jacoco/jacoco-resources";

    public enum JobStatus {

        //tinyint
        INITIAL(10, "初始数据"),
        WAITING(11, "待执行"),

        CLONING(20, "下载代码中"),
        CLONE_DONE(21, "下载代码成功"),
        CLONE_FAIL(22, "下载代码失败"),

        COMPILING(30, "编译中"),
        COMPILE_DONE(31, "编译成功"),
        COMPILE_FAIL(32, "编译失败"),

        DIFF_METHODS_EXECUTING(40, "计算增量方法中"),
        DIFF_METHOD_DONE(41, "计算增量方法成功"),
        DIFF_METHOD_FAIL(42, "计算增量方法失败"),

        ADDMODULING(50, "添加集成模块中"),
        ADDMODULE_DONE(51, "添加集成模块成功"),
        FAILADDMODULE(52, "添加集成自模块失败"),

        UNITTESTEXECUTING(60, "单元测试执行中"),
        UNITTEST_DONE(61, "执行单元测试成功"),
        UNITTEST_FAIL(62, "执行单元测试失败"),

        REPORTGENERATING(70, "生成报告中"),
        GENERATEREPORT_DONE(71, "生成报告成功"),
        GENERATEREPORT_FAIL(72, "生成报告失败"),

        REPORTPARSING(80, "分析报告中"),
        PARSEREPORT_DONE(81, "分析报告成功"),
        FAILPARSEREPOAT(82, "分析报告失败"),

        REPORTCOPYING(90, "复制报告中"),
        COPYREPORT_DONE(91, "复制报告成功"),
        COPYREPORT_FAIL(92, "复制报告失败"),

        SUCCESS(100, "执行成功"),
        NODIFF(101, "无增量"),
        TIMEOUT(102, "超时"),
        REMOVE_FILE_ING(103, "删除源文件中"),
        REMOVE_FILE_DONE(104, "删除源文件成功"),
        REMOVE_FILE_FAIL(105, "删除源文件失败"),

        ENVREPORT_FAIL(111, "统计功能测试增量覆盖率失败"),
        WAITING_PULL_EXEC(112,"等待统计功能测试增量覆盖率中");



        private int value;
        private String desc;

        JobStatus(int value, String desc) {
            this.value = value;
            this.desc = desc;

        }

        public int val() {
            return this.value;
        }

        public String desc() {
            return desc;
        }

        public static String desc(int value) {
            for (JobStatus type : JobStatus.values()) {
                if (type.val() == value) {
                    return type.desc();
                }
            }
            return "unknown";
        }
    }

    public enum ReportType {
        FULL(1, "全量覆盖率"),
        DIFF(2, "增量覆盖率");
        private int value;
        private String desc;

        ReportType(int value, String desc) {
            this.value = value;
            this.desc = desc;

        }

        public int val() {
            return this.value;
        }

        public String desc() {
            return desc;
        }

        public static String desc(int value) {
            for (JobStatus type : JobStatus.values()) {
                if (type.val() == value) {
                    return type.desc();
                }
            }
            return "unknown";
        }

    }

    public enum CoverageFrom {
        UNIT(1, "单元测试"),
        ENV(2, "EnableSchedule"),
        MAGIC(3,"Magic调用"),
        NoSchedule(4,"NoSchedule");
        private int value;
        private String desc;

        CoverageFrom(int value, String desc) {
            this.value = value;
            this.desc = desc;

        }

        public int val() {
            return this.value;
        }

        public String desc() {
            return desc;
        }

        public static String desc(int value) {
            for (JobStatus type : JobStatus.values()) {
                if (type.val() == value) {
                    return type.desc();
                }
            }
            return "unknown";
        }

    }

}
