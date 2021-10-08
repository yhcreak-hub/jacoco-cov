package com.xiaoju.basetech.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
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

@Log4j2
@Service
public class ExactTestServiceImpl implements ExactTestService {

    @Autowired
    private DeployInfoDao deployInfoDao;

    @Autowired
    private XmlUtils xmlUtils;

    @Override
    public Map<String,List<String>> getApi(GetApiParam getApiParam){
        List<String> coveredMethodList = getApiList(getApiParam.getJobRecordUuid(), "1");
        List<String> coveredApiList = new ArrayList<>();
        for(String method : coveredMethodList){
            coveredApiList.addAll(getApiListByMethod(getApiParam.getApplicationName(),method));
        }
        log.info("this is apiList = " + coveredApiList);

        List<String> unCoveredMethodList = getApiList(getApiParam.getJobRecordUuid(), "0");
        List<String> unCoveredApiList = new ArrayList<>();
        for(String method : unCoveredMethodList){
            unCoveredApiList.addAll(getApiListByMethod(getApiParam.getApplicationName(),method));
        }
        log.info("this is apiList = " + unCoveredApiList);
        Map<String,List<String>> map = new HashMap<>();
        map.put("covered",coveredApiList);
        map.put("unCovered",unCoveredApiList);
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
        log.info("调用gtrace appName = {} , serviceName = {} , result = {} ",appName,serviceName,result);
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
