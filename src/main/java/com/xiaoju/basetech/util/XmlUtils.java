package com.xiaoju.basetech.util;

import com.xiaoju.basetech.entity.ErrorCode;
import com.xiaoju.basetech.entity.ResponseException;
import lombok.extern.log4j.Log4j2;
import org.apache.coyote.http2.StreamException;
import org.dom4j.*;
import org.dom4j.io.SAXReader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.xml.sax.EntityResolver;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.util.*;

@Log4j2
@Component
public class XmlUtils {
    @Value(value = "impl,")
    private String packageReg;

    @Value(value = "<init>,tostring,<clinit>")
    private String methodReg;
    //test xml
    //private static String filename = "/Users/apple/super-jacoco/clonecode/jacocoxmlreporttest7/release_module-hcare-web_yeal_20210909/test.xml";
    /**
     * @author chenyh6
     * @param filename jacoco的xml版本文件绝对路径
     * @param isCovered 0：未覆盖方法，1：已经覆盖方法
     * @return 返回包、类及方法
     */
    public  Map<String , Map<String , List<String>>> parserXml(String filename, String isCovered) {
        File inputXml = new File(filename);
        SAXReader saxReader = new SAXReader();
        Map<String , Map<String , List<String>>> packageMap = new HashMap<>();
        try {
            Document document = saxReader.read(inputXml);
            Element root = document.getRootElement();
            for (Iterator i = root.elementIterator(); i.hasNext(); ) {
                Element element = (Element) i.next();
                if(checkElement(element)){
                    Map<String,List<String>> classMap = new HashMap<>();
                    for (Iterator j = element.elementIterator(); j.hasNext(); ) {
                        Element node = (Element) j.next();
                        if(checkElement(node)){
                            List<String> list = new ArrayList<>();
                            for(Iterator m = node.elementIterator(); m.hasNext();){
                                Element method = (Element)m.next();
                                if(checkElement(method)){
                                    for(Iterator t = method.elementIterator(); t.hasNext();){
                                        Element type = (Element)t.next();
                                        if(checkElement(type)){
                                            //如果入参在规定内，则按照规定返回，否则返回全部，0：未覆盖，1：覆盖
                                            if(Arrays.asList("0","1").contains(isCovered)){
                                                if(type.attributeValue("covered").equals(isCovered))
                                                {
                                                    list.add(method.attributeValue("name"));
                                                }
                                            }
                                            else
                                                list.add(method.attributeValue("name"));
                                        }
                                    }
                                }
                            }
                            if(list.size()!=0){
                                //sourcefilename（*.java) 可以改为name (*/*/*)
                                classMap.put(node.attributeValue("sourcefilename"),list);
                            }
                        }

                    }
                    if(classMap.size()!=0){
                        packageMap.put(element.attributeValue("name"),classMap);
                    }
                }
            }
            log.info("xml解析结果为："+JsonUtils.toJson(packageMap));
        } catch (DocumentException e) {
            log.error(e.getMessage());
        }
        return packageMap;
    }

    class IgnoreDTDEntityResolver implements EntityResolver {
        @Override
        public InputSource resolveEntity(String arg0, String arg1) throws SAXException, IOException {
            return new InputSource(new ByteArrayInputStream("<?xml version='1.0' encoding='UTF-8'?>".getBytes()));
        }
    }
    /**
     *
     * @param filename xml文件绝对路径
     * @return 返回类、方法及是否覆盖的信息
     */
    public Map<String,Map<String,String>> parserXml2(String filename) {

        SAXReader saxReader = new SAXReader();
        Map<String,Map<String,String>> classMap = new HashMap<>();
        File inputXml = new File(filename);
        if(!inputXml.exists())
        {
            log.error("xmlreport 不存在 , 请重新触发jacoco覆盖率执行生成最新报告");
            throw new ResponseException(ErrorCode.INVALID_PARAMETER.getCode(),ErrorCode.INVALID_PARAMETER.getMsg("uuid"));

        }
        try {

            saxReader.setEntityResolver(new IgnoreDTDEntityResolver());
            Document document = saxReader.read(inputXml);
            Element root = document.getRootElement();
            for (Iterator i = root.elementIterator(); i.hasNext(); ) {
                Element element = (Element) i.next();
                if(checkElement(element)){
                    for (Iterator j = element.elementIterator(); j.hasNext(); ) {
                        Element node = (Element) j.next();
                        if(checkElement(node)){
                            Map<String,String> methodMap = new HashMap<>();
                            for(Iterator m = node.elementIterator(); m.hasNext();){
                                Element method = (Element)m.next();
                                if(checkElement(method)){
                                    for(Iterator t = method.elementIterator(); t.hasNext();){
                                        Element type = (Element)t.next();
                                        if(checkElement(type)){
                                            //如果入参在规定内，则按照规定返回，否则返回全部，0：未覆盖，1：覆盖
                                            methodMap.put(method.attributeValue("name"),type.attributeValue("covered"));
                                        }
                                    }
                                }
                            }
                            if(methodMap.size()!=0){
                                classMap.put(node.attributeValue("name"),methodMap);
                            }
                        }

                    }
                }
            }
        } catch (DocumentException e) {
            log.error(e.getMessage());
        }
        return classMap;
    }

    /**
     * 校验节点信息
     * @param element
     * @return
     */
    public Boolean checkElement(Element element){
        Boolean blean = Boolean.TRUE;
//        List<String> packageList = Arrays.asList(packageReg.split(","));
//        List<String> methodList = Arrays.asList(methodReg.split(","));

        String elName = element.getName().toLowerCase();
//        if(elName.equals("package")){
//            for(String list : packageList){
//                if(element.attributeValue("name").toLowerCase().contains(list)){
//                    blean = Boolean.TRUE;
//                    break;
//                }
//            }
//        }
//        else if(elName.equals("class")){
//            if(element.attributeValue(("name")).endsWith("Impl")){
//                blean = Boolean.TRUE;
//            }
//        }
//        else if(elName.equals("method")){
//            blean = Boolean.TRUE;
//            for(String list : methodList){
//                if(element.attributeValue("name").toLowerCase().equals(list)){
//                    blean = Boolean.FALSE;
//                    break;
//                }
//            }
//        }
        if(elName.equals("counter")){
            if(!element.attributeValue("type").toLowerCase().equals("method")){
                blean = Boolean.FALSE;
            }
        }
        return blean;
    }

    /**
     * 返回方法入参
     * @param desc
     * @return
     * @TODO 多个入参情况
     */
    public String getMethodArgs(String desc){
        if(desc.startsWith("()")){
            return "()";
        }
        String args = desc.substring(desc.indexOf("(")+2,desc.indexOf(")"));
        List<String> list = Arrays.asList(args.split(";"));
        StringBuffer sb = new StringBuffer();
        sb.append("(");
        for(String l : list){
            sb.append(l.substring(l.lastIndexOf("/")+1));
        }
        sb.append(")");

        return sb.toString();
    }


    public List<Map<String,Object>> parserXmlETF(String filename) {

        SAXReader saxReader = new SAXReader();
        List<Map<String,Object>> list = new ArrayList<>();
        File inputXml = new File(filename);
        if(!inputXml.exists())
        {
            log.error("xmlreport 不存在 , 请重新触发jacoco覆盖率执行生成最新报告");
            throw new ResponseException(ErrorCode.INVALID_PARAMETER.getCode(),ErrorCode.INVALID_PARAMETER.getMsg("uuid"));

        }
        try {

            saxReader.setEntityResolver(new IgnoreDTDEntityResolver());
            Document document = saxReader.read(inputXml);
            Element root = document.getRootElement();
            //第一层
            for (Iterator i = root.elementIterator(); i.hasNext(); ) {
                Element element = (Element) i.next();
                if(checkElement(element)){
                    //第二层
                    for (Iterator j = element.elementIterator(); j.hasNext(); ) {
                        Element node = (Element) j.next();
                        if(checkElement(node)){
                            Map<String,String> methodMap = new HashMap<>();
                            //第三层
                            Map<String,Object> classMap = new HashMap<>();

                            for(Iterator m = node.elementIterator(); m.hasNext();){
                                Element method = (Element)m.next();
                                String name = method.getName();
                                String text = method.getText();
                                if(method.getName().equals("UnderlyingSecurityID")){
                                    classMap.put("UnderlyingSecurityID",method.getText());
                                }else if(method.getName().equals("UnderlyingSecurityIDSource")) {
                                    classMap.put("UnderlyingSecurityIDSource", method.getText());
                                }
                            }
                            classMap.put("DeliveryQty",0);
                            classMap.put("SubstCash",10000);
                            list.add(classMap);
//                            if(methodMap.size()!=0){
//                                classMap.put(node.attributeValue("name"),methodMap);
//                            }
                        }

                    }
                }
            }
        } catch (DocumentException e) {
            log.error(e.getMessage());
        }
        return list;
    }
}
