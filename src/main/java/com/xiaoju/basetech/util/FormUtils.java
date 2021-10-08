package com.xiaoju.basetech.util;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.Charset;
import java.util.*;

/**
 * @program:
 * @description:
 * @author:
 * @create:
 **/
public final class FormUtils {
    private static final Charset CHARSET = Charset.forName("UTF-8");

    public static Map<String, Object> toMap(String formData) {
        String[] params = formData.split("&");
        Map<String, Object> paraMap = new HashMap<>();
        for (String param : params) {
            if ("".equals(param)) {
                continue;
            }
            String[] pair = param.split("=", 2);
            String name = pair[0];
            String value = pair[1];
            try {
                value = URLDecoder.decode(value, "UTF-8");
            } catch (UnsupportedEncodingException ignored) {

            }
            paraMap.put(name, value);
        }
        return paraMap;
    }

    public static String toFormString(Map<String, Object> map) {
        List<String> nameValuePairs = new LinkedList<>();
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            String name = entry.getKey();
            String value = String.valueOf(entry.getValue());
            try {
                value = URLEncoder.encode(value, "UTF-8");
            } catch (UnsupportedEncodingException ignored) {

            }
            String nameValuePair = String.format("%s=%s", name, value);
            nameValuePairs.add(nameValuePair);
        }
        return String.join("&", nameValuePairs);
    }

    public static <T> List<T> mapToList(Map<String,T> map){
        return new ArrayList(map.values());
    }

//    public static List<String> mapListToList(Map<String,List<String>> mapList){
//
//    }

}
