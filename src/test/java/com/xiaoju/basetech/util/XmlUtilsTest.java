package com.xiaoju.basetech.util;

import com.xiaoju.basetech.BaseTest;
import com.xiaoju.basetech.service.impl.ExactTestServiceImpl;
import org.junit.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;


public class XmlUtilsTest extends BaseTest {

    @Autowired
    private XmlUtils xmlUtils;


        final private String reportXml="/Users/apple/Downloads/pcf_159532_20240103.xml";
//    final private String reportXml="/Users/apple/Downloads/20220804report.xml";


    final private String desc = "(Lcom/greenline/hrs/familydoctor/rpc/share/healthcare/sysoperationlog/dto/SysOperationLogMessageDTO;)Lcom/greenline/hrs/familydoctor/service/healthcare/sysoperationlog/bo/SysOperationLogMessageBO;";
    @Test
    public void  parseXml2Test() throws IOException {
        List<Map<String , Object>> list =  xmlUtils.parserXmlETF(reportXml);
        String s = JsonUtils.toJsonString(list);
        File file = new File("/Users/apple/Downloads/etf.xml");
        FileOutputStream fos = new FileOutputStream(file);
        byte[] bytes = s.getBytes();
        fos.write(bytes);
        System.out.println("this is "+list);
    }

    @Test
    public void getMethodArgsTest(){
        xmlUtils.getMethodArgs(desc);
    }


}
