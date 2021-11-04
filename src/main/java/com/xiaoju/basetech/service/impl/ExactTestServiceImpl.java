package com.xiaoju.basetech.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.xiaoju.basetech.dao.CovApiMethodContrastDao;
import com.xiaoju.basetech.dao.DeployInfoDao;
import com.xiaoju.basetech.entity.*;
import com.xiaoju.basetech.service.ExactTestService;
import com.xiaoju.basetech.util.FormUtils;
import com.xiaoju.basetech.util.HttpUtils;
import com.xiaoju.basetech.util.JsonUtils;
import com.xiaoju.basetech.util.XmlUtils;
import lombok.extern.java.Log;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Log4j2
@Service
public class ExactTestServiceImpl implements ExactTestService {

    @Autowired
    private DeployInfoDao deployInfoDao;

    @Autowired
    private CovApiMethodContrastDao covApiMethodContrastDao;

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
        if(covApiMethodContrastEntity == null || "[]".equals(covApiMethodContrastEntity.getApiCovered()) || "".equals(covApiMethodContrastEntity.getApiCovered())){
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
     *
     * @param getApiParam
     * @return
     */
    @Override
    public Map<String,List<String>> getApiMapList(GetApiParam getApiParam){
        List<String> coveredMethodList = getApiList(getApiParam.getJobRecordUuid(), "1");
        List<String> coveredApiList = new ArrayList<>();
        for(String method : coveredMethodList){
            coveredApiList.addAll(getApiListByMethod(getApiParam.getApplicationName(),method));
        }
        log.info("this is apiList = " + coveredApiList);

        List<String> missedMethodList = getApiList(getApiParam.getJobRecordUuid(), "0");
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
    public List<String> getApiList(String uuid,String isCovered){
        List<String> list = new ArrayList<>();
        try{
            DeployInfoEntity deployInfoEntity = deployInfoDao.queryDeployId(uuid);
            String codePath = deployInfoEntity.getCodePath();
            if(null == codePath || "".equals(codePath)){
                throw new ResponseException(ErrorCode.INVALID_PARAMETER.getCode(),ErrorCode.INVALID_PARAMETER.getMsg("codePath is not valid"));
            }
            String xmlReportPath = codePath+"/xmlreport.xml";
            //获取
            Map<String,List<String>> map = xmlUtils.parserXml2(xmlReportPath,isCovered);
            Iterator iterator = map.keySet().iterator();
            while(iterator.hasNext()){
                Object o = iterator.next();
                String classShortPath = convertClassPath(o.toString());
                for(String l :map.get(o)){
                    list.add( classShortPath + "." + l);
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

    public String getApiByMethod(String appName,String method){
        GtraceUpstreamParam gtraceUpstreamParam = new GtraceUpstreamParam();
        gtraceUpstreamParam.setAppName(appName);
        gtraceUpstreamParam.setServiceName(method);
        gtraceUpstreamParam.setStartTime("1633536000000");
        gtraceUpstreamParam.setEndTime("1633622399000");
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
}
