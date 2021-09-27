package com.xiaoju.basetech.util;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.JSONPath;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.IOException;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public final class JsonUtils {

    private JsonUtils(){}

    private static final ObjectMapper objectMapper = new ObjectMapper();

    static {
        objectMapper.disable(SerializationFeature.FAIL_ON_EMPTY_BEANS);
        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    public static String toJson(Object object) {
        String json;
        try {
            json = objectMapper.writeValueAsString(object);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("json serialization error", e);
        }
        return json;
    }

    public static String toPrettyJson(Object object) {
        String json;
        try {
            json = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(object);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("json serialization error", e);
        }
        return json;
    }

    public static <T> T toObject(String json, Class<T> clazz) {
        try {
            return objectMapper.readValue(json, clazz);
        } catch (IOException e) {
            throw new RuntimeException("json deserialization error", e);
        }
    }

    public static <T> List<T> toObjectList(String json, Class<T> clazz) {
        JavaType javaType = objectMapper.getTypeFactory().constructParametricType(LinkedList.class, clazz);
        try {
            return objectMapper.readValue(json, javaType);
        } catch (IOException e) {
            throw new RuntimeException("json list deserialization error", e);
        }
    }

    public static String toJsonString(Object object) {
        return JSON.toJSONString(object);
    }

    public static String toJsonString(Map<String, Object> map) {
        return JSON.toJSONString(map);
    }

    public static String toJsonString(List<Object> list) {
        return JSON.toJSONString(list);
    }

    public static JSONObject toJsonObject(String jsonString) {
        return JSON.parseObject(jsonString);
    }

    public static JSONArray toJsonArray(String jsonString) {
        return JSON.parseArray(jsonString);
    }

    public static JSONObject toJsonObject(Object object) {
        return (JSONObject) JSON.toJSON(object);
    }

    public static JSONArray toJsonArray(List<Object> object) {
        return (JSONArray) JSON.toJSON(object);
    }

    public static <T> T toObject(Map<String, Object> map, Class<T> clazz) {
        return JSON.parseObject(toJsonString(map), clazz);
    }

    public static <T> List<T> toObjectList(List<Object> list, Class<T> clazz) {
        return JSON.parseArray(toJsonString(list), clazz);
    }

    public static Object readPath(String jsonString, String jsonPath) {
        return JSONPath.read(jsonString, jsonPath);
    }
}
