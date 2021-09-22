package com.xiaoju.basetech.util;

import lombok.extern.java.Log;
import lombok.extern.log4j.Log4j2;
import org.dom4j.*;
import org.dom4j.io.SAXReader;
import org.dom4j.io.OutputFormat;
import org.dom4j.io.XMLWriter;
import org.junit.Test;
import org.springframework.context.event.EventListenerMethodProcessor;

import java.io.File;
import java.util.*;

@Log4j2
public class XmlUtils {

//    private String filename = "/Users/apple/super-jacoco/clonecode/jacocoxmlreporttest7/release_module-hcare-web_yeal_20210909/test.xml";

    /**
     * @author chenyh6
     * @param filename jacoco的xml版本文件绝对路径
     * @param isCovered 0：未覆盖方法，1：已经覆盖方法
     */
    public Map<String , Map<String , List<String>>> parserXml(String filename, String isCovered) {
        File inputXml = new File(filename);
        SAXReader saxReader = new SAXReader();
        Map<String , Map<String , List<String>>> packageMap = new HashMap<>();
        try {
            Document document = saxReader.read(inputXml);
            Element root = document.getRootElement();
            for (Iterator i = root.elementIterator(); i.hasNext(); ) {
                Element element = (Element) i.next();
                if(element.getName().equals("package")){
                    Map<String,List<String>> classMap = new HashMap<>();
                    for (Iterator j = element.elementIterator(); j.hasNext(); ) {
                        Element node = (Element) j.next();
                        if(node.getName().equals("class")){
                            List<String> list = new ArrayList<>();
                            for(Iterator m = node.elementIterator(); m.hasNext();){
                                Element method = (Element)m.next();
                                if(method.getName().equals("method") && !method.attributeValue("name").equals("<init>")){
                                    for(Iterator t = method.elementIterator(); t.hasNext();){
                                        Element type = (Element)t.next();
                                        if(type.getName().equals("counter") && type.attributeValue("type").equals("METHOD")){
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
}
