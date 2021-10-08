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


    final private String reportXml="/Users/apple/Downloads/test1.xml";

    final private String desc = "(Lcom/greenline/hrs/familydoctor/rpc/share/healthcare/sysoperationlog/dto/SysOperationLogMessageDTO;)Lcom/greenline/hrs/familydoctor/service/healthcare/sysoperationlog/bo/SysOperationLogMessageBO;";
    @Test
    public void  parseXml2Test(){
        Map<String, List<String>> map =  xmlUtils.parserXml2(reportXml,"1");
    }

    @Test
    public void getMethodArgsTest(){
        xmlUtils.getMethodArgs(desc);
    }


}
