package com.xiaoju.basetech.util;

import com.xiaoju.basetech.BaseTest;
import com.xiaoju.basetech.service.impl.ExactTestServiceImpl;
import org.junit.Test;
import org.springframework.beans.factory.annotation.Autowired;
import java.util.List;
import java.util.Map;


public class XmlUtilsTest extends BaseTest {

    @Autowired
    private XmlUtils xmlUtils;


    final private String reportXml="/Users/apple/Downloads/20220712_doctorPatientGroup_v1.3_xuzy.xml";
//    final private String reportXml="/Users/apple/Downloads/20220804report.xml";


    final private String desc = "(Lcom/greenline/hrs/familydoctor/rpc/share/healthcare/sysoperationlog/dto/SysOperationLogMessageDTO;)Lcom/greenline/hrs/familydoctor/service/healthcare/sysoperationlog/bo/SysOperationLogMessageBO;";
    @Test
    public void  parseXml2Test(){
        Map<String, Map<String , String>> map =  xmlUtils.parserXml2(reportXml);
        System.out.println("this is "+map);
    }

    @Test
    public void getMethodArgsTest(){
        xmlUtils.getMethodArgs(desc);
    }


}
