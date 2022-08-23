package com.xiaoju.basetech.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.xiaoju.basetech.dao.CovApiMethodContrastDao;
import com.xiaoju.basetech.dao.CovMethodDao;
import com.xiaoju.basetech.dao.DeployInfoDao;
import com.xiaoju.basetech.dao.ServiceInfoDao;
import com.xiaoju.basetech.entity.*;
import com.xiaoju.basetech.service.CodeCovService;
import com.xiaoju.basetech.service.ExactTestService;
import com.xiaoju.basetech.util.*;
import jodd.io.FileUtil;
import lombok.extern.java.Log;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang3.StringUtils;
import org.joda.time.DateTime;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.*;
import java.util.stream.Collectors;

import static com.xiaoju.basetech.util.Constants.CODE_ROOT;
import static com.xiaoju.basetech.util.Constants.REPORT_PATH;

@Log4j2
@Service
public class ExactTestServiceImpl implements ExactTestService {

    private static final String JACOCO_PATH = System.getProperty("user.home") + "/super-jacoco/org.jacoco.cli-1.0.2-SNAPSHOT-nodeps.jar";

    private static final String EXEC_PATH = System.getProperty("user.home") + "/super-jacoco/exec/";
    //普通命令超时时间是10分钟,600000L 143
    private static final Long CMD_TIMEOUT = 600000L;

    @Autowired
    private CodeCovService codeCovService;

    @Autowired
    private GitHandler gitHandler;

    @Autowired
    private DeployInfoDao deployInfoDao;

    @Autowired
    private CovApiMethodContrastDao covApiMethodContrastDao;

    @Autowired
    private CovMethodDao covMethodDao;

    @Autowired
    private ServiceInfoDao serviceInfoDao;

    @Autowired
    private XmlUtils xmlUtils;

    /**
     * 从DB获取数据
     * @param getApiParam
     * @return
     */
    @Override
    public Map<String,List<String>> getApiMapListFromDb(GetApiParam getApiParam){
        CovApiMethodContrastEntity covApiMethodContrastEntity = covApiMethodContrastDao.queryCovApiMethodContrast(getApiParam.getJobRecordUuid());
        if(covApiMethodContrastEntity == null){
            log.info("DB不存在接口数据,实时拉取");
            return getApiMapList(getApiParam);
        }
        Map<String,List<String>> mapList = new HashMap<>();
        String apiCovered = covApiMethodContrastEntity.getApiCovered();
        String str = apiCovered.substring(1,apiCovered.length()-1);
        List<String> apiCoveredList = new ArrayList<>();
        if(!"".equals(str)){
            apiCoveredList = Arrays.asList(str.split(",")).stream().map(s -> (s.trim())).collect(Collectors.toList());
        }
        String apiMissed = covApiMethodContrastEntity.getApiMissed();
        String str2 = apiMissed.substring(1,apiMissed.length()-1);
        List<String> apiMissedList = new ArrayList<>();
        if(!"".equals(str2)){
            apiMissedList = Arrays.asList(str2.split(",")).stream().map(s -> (s.trim())).collect(Collectors.toList());
        }
        mapList.put("covered",apiCoveredList);
        mapList.put("missed",apiMissedList);
        return mapList;

    }


    /**
     * @desc
     * @param getApiParam
     * @return
     */
    @Override
    public Map<String,List<String>> getApiMapList(GetApiParam getApiParam){
        List<String> coveredMethodList = getApiList(getApiParam.getJobRecordUuid());
        List<String> coveredApiList = new ArrayList<>();
        for(String method : coveredMethodList){
            coveredApiList.addAll(getApiListByMethod(getApiParam.getApplicationName(),method));
        }
        log.info("this is apiList = " + coveredApiList);

        List<String> missedMethodList = getApiList(getApiParam.getJobRecordUuid());
        List<String> missedApiList = new ArrayList<>();
        for(String method : missedMethodList){
            missedApiList.addAll(getApiListByMethod(getApiParam.getApplicationName(),method));
        }
        log.info("this is missedApiList = " + missedApiList);
        //原打算入库，存在数据过长，db存储资源消耗较大
        CovApiMethodContrastEntity covApiMethodContrastEntity = new CovApiMethodContrastEntity();
        covApiMethodContrastEntity.setApplicationName(getApiParam.getApplicationName());
        covApiMethodContrastEntity.setJobRecordUuid(getApiParam.getJobRecordUuid());
        covApiMethodContrastEntity.setApiCovered(coveredApiList.toString());
        covApiMethodContrastEntity.setApiMissed(missedApiList.toString());
//        covApiMethodContrastEntity.setMethodCovered(coveredMethodList.toString());
//        covApiMethodContrastEntity.setMethodMissed(missedMethodList.toString());
        covApiMethodContrastEntity.setGmtCreated(new Date());
        covApiMethodContrastEntity.setGmtModified(new Date());
        covApiMethodContrastEntity.setGmtDeleted(new Date(1665453653000L));
        covApiMethodContrastEntity.setIsDeleted(0);
        CovApiMethodContrastEntity covApiMethodContrastEntity1 = covApiMethodContrastDao.queryCovApiMethodContrast(covApiMethodContrastEntity.getJobRecordUuid());
        if(covApiMethodContrastEntity1 == null){
            covApiMethodContrastDao.insertCovApiMethodContrast(covApiMethodContrastEntity);
        }else
            covApiMethodContrastDao.updateCovApiMethodContrast(covApiMethodContrastEntity);
        Map<String,List<String>> map = new HashMap<>();
        map.put("covered",coveredApiList);
        map.put("missed",missedApiList);
        return map;
    }

    @Override
    public List<String> getApiList(String uuid){
        List<String> list = new ArrayList<>();
        try{
            DeployInfoEntity deployInfoEntity = deployInfoDao.queryDeployId(uuid);
            String codePath = deployInfoEntity.getCodePath();
            if(null == codePath || "".equals(codePath)){
                throw new ResponseException(ErrorCode.INVALID_PARAMETER.getCode(),ErrorCode.INVALID_PARAMETER.getMsg("codePath is not valid"));
            }
            String xmlReportPath = codePath+"/xmlreport.xml";
            //获取
            Map<String,Map<String, String>> map = xmlUtils.parserXml2(xmlReportPath);
            Iterator iterator = map.keySet().iterator();
            while(iterator.hasNext()){
                Object o = iterator.next();
                String classShortPath = convertClassPath(o.toString());
                Iterator iterator1 = map.get(o).keySet().iterator();
                while(iterator1.hasNext()){
                    Object p = iterator.next();

                    list.add(map.get(o).get(p));
                }
            }

        }catch(Exception e){
            log.error(e);
        }
        return list;
    }

    //类名
    public String convertClassPath(String classPath){
        if(classPath.endsWith("Impl")){
            classPath = classPath.substring(classPath.lastIndexOf("/")+1,classPath.length()-4);
        }
        return classPath;
    }

    /**
     * 从gtrace获取API
     * @param appName
     * @param method
     * @return
     */
    public String getApiByMethod(String appName,String method){
        GtraceUpstreamParam gtraceUpstreamParam = new GtraceUpstreamParam();
        gtraceUpstreamParam.setAppName(appName);
        gtraceUpstreamParam.setServiceName(method);
        gtraceUpstreamParam.setStartTime("1659865717000");
        gtraceUpstreamParam.setEndTime("1660124917850");
        gtraceUpstreamParam.setPageNo(0);
        gtraceUpstreamParam.setPageSize(10);
        String result = HttpUtils.postJsonArray("http://gtrace.guahao.cn/api/gtrace/dependency/query/upstream",gtraceUpstreamParam);

        return result;
    }

    public List<String> getApiListByMethod(String appName ,String serviceName){
        String result = getApiByMethod(appName,serviceName);
//        log.info("调用gtrace appName = {} , serviceName = {} , result = {} ",appName,serviceName,result);
        JSONObject jsonObject = JsonUtils.toJsonObject(result);
        int totalCount = (int)jsonObject.getJSONObject("data").get("totalCount");
        if(totalCount == 0){
            return Collections.EMPTY_LIST;
        }
        List<String> list = new ArrayList<>();
        for(int i=0;i<totalCount;i++){
            String appName1 = jsonObject.getJSONObject("data").getJSONArray("results").getJSONObject(i).get("appName").toString();
            String serviceName1 = jsonObject.getJSONObject("data").getJSONArray("results").getJSONObject(i).get("serviceName").toString();
            if("api-gateway-web".equals(appName1)){
                list.add(serviceName1);
                continue;
            }
            list.addAll(getApiListByMethod(appName1,serviceName1));
        }
        return list;
    }

    /**
     * 用于生成api和接口（需要传入系统map）的关系
     * @param param
     * @return
     */
    public Map<String,Map<String,String>> getMethodByApi(CovGetMethodByApiParam param){
//        List<String> serviceList = new ArrayList<>();
        //循环调用覆盖率并生成xml报告
        for(Iterator appName = param.getAppInfo().keySet().iterator(); appName.hasNext(); ){
            Object s = appName.next();
            //下载并编译代码
            cloneAndCompile(s.toString());
//            serviceList.add(s.toString());
        }
        EnvCoverRequest envCoverRequest;
        Map<String,Map<String,String>> map = new HashMap<>();
        //循环调用覆盖率并生成xml报告
        List<String> apiList = param.getApiId();
        Iterator<String> iter=apiList.iterator();
        while(iter.hasNext()){
            Iterator appName = param.getAppInfo().keySet().iterator();
            String apiId = iter.next();
            //自动化
            if(param.getModel().equals("1")) {
                String res = HttpUtils.get("http://magic.guahao-test.com/proxy/runner/runSingleTestCase?staffCreated=chenyh6&tcId=" + apiId + "&envId=2554");
            }
            while( appName.hasNext() ){
                Object s = appName.next();
                envCoverRequest =  param.getAppInfo().get(s.toString());
                envCoverRequest.setUuid(s.toString()+"_"+apiId);
                String xmlPath = calculateCov(s.toString(),envCoverRequest);
                CovMethodDTO covMethodDTO = new CovMethodDTO();
                covMethodDTO.setApiId(apiId);
                covMethodDTO.setAppId(envCoverRequest.getAppId());
                covMethodDTO.setModel(param.getModel());
                covMethodDTO.setXmlPath(xmlPath);
                getMethodByXmlReport(covMethodDTO);
            }
        }


        return map;
    }

    /**
     * 从xml报告获取方法列表
     * @param covMethodDTO
     */
    public List<Map<String,List<String>>> getMethodByXmlReport(CovMethodDTO covMethodDTO){
        //xml报告所在路径
        String s =covMethodDTO.getXmlPath();
        //获取所有方法和类
        //class,method,covered(1 or 0)
        Map<String,Map<String,String>> map = xmlUtils.parserXml2(s);
        Map<String,List<String>> firstMap = new HashMap<>();
        Map<String,List<String>> secondMap = new HashMap<>();
        List<Map<String,List<String>>> rList = new ArrayList<>();
        CovMethodEntity covMethodEntity = new CovMethodEntity();
        try{
            //保存method和apiId的关系
            Iterator cn = map.keySet().iterator();
            //classname循环
            while( cn.hasNext()) {
                String className = cn.next().toString();
                Map<String, String> methodMap = map.get(className);
                List<String> firstMethodList = new ArrayList<>();
                List<String> secondMethodList = new ArrayList<>();
                Iterator mn = methodMap.keySet().iterator();
                //methodname循环
                while ( mn.hasNext()) {
                    String methodName = mn.next().toString();
                    //删选方法和类是否
                    if(filterMethod(className,methodName)){
                        //获取满足条件的列表
                        if(methodMap.get(methodName).equals(covMethodDTO.getModel())) {
                            //覆盖到的的方法列表
                            firstMethodList.add(methodName);
                            if (methodMap.get(methodName).equals("1")) {
                                covMethodEntity.setApiId(covMethodDTO.getApiId());
                                covMethodEntity.setAppId(covMethodDTO.getAppId());
                                covMethodEntity.setClassName(className);
                                covMethodEntity.setMethodName(methodName);
                                covMethodEntity.setMethodId(1);
                                covMethodEntity.setGmtCreated(new Date());
                                covMethodEntity.setGmtModified(new Date());
                                CovMethodEntity r = covMethodDao.queryCovMethod(covMethodEntity);
                                if (r == null) {
                                    covMethodDao.insertCovMethod(covMethodEntity);
                                } else
                                    covMethodDao.updateCovMethod(covMethodEntity);
                            }
                        }else{
                            //未覆盖到的方法
                            secondMethodList.add(methodName);
                        }
                    }
                }
                //类和方法列表
                firstMap.put(className,firstMethodList);
                secondMap.put(className,secondMethodList);
            }
            //满足条件的结果集
            rList.add(0,firstMap);
            //相反条件的结果集
            rList.add(1,secondMap);
            log.info("this is all method " + JsonUtils.toJsonString(map));
        }catch (Exception e){
            throw new ResponseException(e.getMessage());
        }
        return rList;
    }

    /**
     * 过滤class&method，决定是否落库， todo 过滤规则优化
     * @param className
     * @param methodName
     * @return
     */
    public Boolean filterMethod(String className, String methodName){
        String cs = "/vo/,/param/,/pojo/,/dataobject/,/param/,/bo/";
        String ms = "<init>,lambda";
        String[] csArr = cs.split(",");
        String[] msArr = ms.split(",");
        return !StringUtils.containsAny(className.toLowerCase(),csArr) && !StringUtils.containsAny(methodName.toLowerCase(),msArr);
    }

    public void cloneAndCompile(String serviceName){
        String nowLocalPath = CODE_ROOT + serviceName;
        String[] compileCmd = new String[]{"cd " + nowLocalPath + " && mvn clean compile "};
        try{
            if (new File(nowLocalPath + "/").exists()) {
                FileUtil.cleanDir(nowLocalPath + "/");
            }
            //下载代码
            if(0!=gitHandler.cloneByToken(gitHandler.getGitLabInfo(serviceName).getGitSSHurl(),nowLocalPath,"master")){
                throw new ResponseException("代码下载失败");
            }
            //编译代码
            int exitCode = CmdExecutor.executeCmd(compileCmd, 600000L);
            if (exitCode != 0) {
                throw new ResponseException("代码编译失败");
            }
        }catch(Exception e){
            log.error(e);
        }
    }

    public String calculateCov(String serviceName,EnvCoverRequest envCoverRequest){
        String uuid = envCoverRequest.getUuid();
        String codePath = CODE_ROOT + serviceName;
        String reportPath = REPORT_PATH + uuid;
        String execPath = EXEC_PATH + uuid;


        try{

            FileUtil.mkdir(reportPath + "/");
            FileUtil.mkdir(execPath + "/");

            int exitCode = CmdExecutor.executeCmd(new String[]{"cd " + reportPath+ "&&java -jar " +
                    JACOCO_PATH + " dump --address " + envCoverRequest.getAddress() + " --port " +
                    envCoverRequest.getPort() + " --destfile "+execPath+"/jacoco.exec --reset"}, CMD_TIMEOUT);
            if (exitCode == 0) {
                //判断是否有多模块
                String subModule = serviceInfoDao.queryServiceInfo(serviceName).getSubModule();
                String pomPath = codePath +subModule+ "/pom.xml";
                ArrayList<String> moduleLists = MavenModuleUtil.getValidModules(pomPath);
                StringBuilder moduleNames = new StringBuilder("");
                for (String module : moduleLists) {
                    moduleNames.append(module + ",");
                }
                String subModulePath = codePath + subModule;
                String[] moduleList = moduleNames.toString().split(",");
                StringBuilder builder = new StringBuilder("java -jar " + JACOCO_PATH + " report " + execPath + "/jacoco.exec ");
                // 单模块的时候没有moduleList
                if (moduleList.length == 0) {
                    builder.append("--sourcefiles "+codePath+"/src/main/java/ ");
                    builder.append("--classfiles "+codePath+"/target/classes/com/ ");
                } else {
                    // 多模块
                    for (String module : moduleList) {
                        if ("" != module) {
                            if (new File(subModulePath + "/" + module + "/src/main/java/").exists()) {
                                builder.append("--sourcefiles "+codePath+"/" + module + "/src/main/java/ ");
                            } else if (new File(subModulePath + "/" + module + "service/src/main/java/").exists()) {
                                builder.append("--sourcefiles "+codePath+"/" + module + "service/src/main/java/ ");
                            } else {
                                builder.append("--sourcefiles "+codePath+"/" + module + " ");
                            }
                            if (new File(subModulePath + "/" + module + "/target/classes/com/").exists()) {
                                builder.append("--classfiles "+codePath+"/" + module + "/target/classes/com/ ");
                            } else if (new File(subModulePath + "/" + module + "service/target/classes/com/").exists()) {
                                builder.append("--classfiles "+codePath+"/" + module + "service/target/classes/com/ ");
                            } else {
                                builder.append("--classfiles "+codePath+"/" + module + " ");
                            }
                        }
                    }
                }
                builder.append(" --encoding utf-8" );
                builder.append(" --xml "+reportPath+"/xmlreport.xml");
                int covExitCode = CmdExecutor.executeCmd(new String[]{"cd " +subModulePath + "&&" + builder.toString()}, CMD_TIMEOUT);
                if(covExitCode == 0 ){
                    return reportPath+"/xmlreport.xml";
                }else{
                    throw new ResponseException("报告生成失败");
                }
            }
        }catch(Exception e){
            log.error(e);
        }
        return "";

    }

}
