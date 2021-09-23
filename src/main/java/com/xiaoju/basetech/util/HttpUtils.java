package com.xiaoju.basetech.util;

import org.apache.http.HttpEntity;
import org.apache.http.HttpResponse;
import org.apache.http.NameValuePair;
import org.apache.http.client.CookieStore;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.entity.UrlEncodedFormEntity;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.client.methods.HttpUriRequest;
import org.apache.http.client.protocol.HttpClientContext;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.StringEntity;
import org.apache.http.entity.mime.MultipartEntityBuilder;
import org.apache.http.impl.client.*;
import org.apache.http.message.BasicNameValuePair;
import org.apache.http.util.EntityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

/**
 * @program: chase
 * @description:
 * @author: Yuxiang.Fang
 * @create: 2018/11/13
 **/
public final class HttpUtils {
    private HttpUtils(){}
    private static final Logger logger = LoggerFactory.getLogger("factory");
//    private static final Logger logger = LoggerFactory.getLogger(HttpUtils.class.getSimpleName());
    private static final CookieStore cookieStore = new BasicCookieStore();
    private static final HttpClientContext httpClientContext = new HttpClientContext();
    private static final CloseableHttpClient CLIENT = HttpClientBuilder.create()
            .setKeepAliveStrategy(new DefaultConnectionKeepAliveStrategy())
            .setRedirectStrategy(new DefaultRedirectStrategy()).setDefaultRequestConfig(
                    RequestConfig.custom().setConnectTimeout(120000).setSocketTimeout(60000)
                            .setConnectionRequestTimeout(60000).build())
            .setDefaultCookieStore(cookieStore).build();
    private static final Charset CHARSET = Charset.forName("UTF-8");

    private static final String CONTENT_TYPE_JSON = "application/json; charset=utf-8";

    public static String postJson(String url, Map<String, Object> map) {
        HttpPost httpPost = new HttpPost(url);
        String jsonString = JsonUtils.toJsonString(map);
        StringEntity stringEntity = new StringEntity(jsonString, CHARSET);
        stringEntity.setContentType(CONTENT_TYPE_JSON);
        httpPost.setEntity(stringEntity);
        return doExecute(httpPost);
    }

    public static String postJsonArray(String url, Object object) {
        HttpPost httpPost = new HttpPost(url);
        String jsonString = JsonUtils.toJsonString(object);
        StringEntity stringEntity = new StringEntity(jsonString, CHARSET);
        stringEntity.setContentType(CONTENT_TYPE_JSON);
        httpPost.setEntity(stringEntity);
        return doExecute(httpPost);
    }

    public static String postJsonArrayList(String url, List<Object> list) {
        HttpPost httpPost = new HttpPost(url);
        String jsonString = JsonUtils.toJsonString(list);
        StringEntity stringEntity = new StringEntity(jsonString, CHARSET);
        stringEntity.setContentType(CONTENT_TYPE_JSON);
        httpPost.setEntity(stringEntity);
        return doExecute(httpPost);
    }

    public static String post(String url, Map<String, Object> map) {
        HttpPost httpPost = new HttpPost(url);
        List<NameValuePair> nameValuePairs = new LinkedList<>();
        map.forEach((name, value) -> nameValuePairs.add(new BasicNameValuePair(name, String.valueOf(value))));
        UrlEncodedFormEntity entity = new UrlEncodedFormEntity(nameValuePairs, CHARSET);
        httpPost.setEntity(entity);
        httpPost.setHeader("Content-Type", "application/x-www-form-urlencoded; charset=utf-8");
        return doExecute(httpPost);
    }

    public static String postMultipart(String url, Map<String, Object> map) {
        HttpPost httpPost = new HttpPost(url);
        MultipartEntityBuilder builder = MultipartEntityBuilder.create();
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            String name = entry.getKey();
            Object value = entry.getValue();
            if (value instanceof File) {
                builder.addBinaryBody(name, (File) value);
            } else if (value instanceof InputStream) {
                builder.addBinaryBody(name, (InputStream) value, ContentType.APPLICATION_OCTET_STREAM, name);
            } else if (value instanceof byte[]) {
                builder.addBinaryBody(name, (byte[]) value, ContentType.APPLICATION_OCTET_STREAM, name);
            } else {
                builder.addTextBody(name, String.valueOf(value));
            }
        }
        httpPost.setEntity(builder.build());
        return doExecute(httpPost);
    }

    public static String get(String url) {
        HttpGet httpGet = new HttpGet(url);
        return doExecute(httpGet);
    }

    public static String get(String url, Map<String, Object> map) {
        HttpGet httpGet = new HttpGet(String.format("%s?%s", url, FormUtils.toFormString(map)));
        httpGet.setHeader("Content-Type", "application/x-www-form-urlencoded; charset=utf-8");
        return doExecute(httpGet);
    }

    private static String doExecute(HttpUriRequest request) {
        request.setHeader("User-Agent", "Mozilla/5.0");
        logger.info("======== {} {}", request.getMethod(), request.getURI().toString());
        System.out.println("======== " + request.getMethod() + "  " + request.getURI().toString());
        if (request instanceof HttpPost) {
            try {
                HttpEntity entity = ((HttpPost) request).getEntity();
                if (entity instanceof StringEntity) {
                    logger.info(EntityUtils.toString(entity, CHARSET));
                    System.out.println(EntityUtils.toString(entity, CHARSET));
                } else if (entity.getClass().getSimpleName().equals("MultipartFormEntity")) {
                    logger.info("multipart form data");
                }
            } catch (IOException ignored) {
                logger.error("log request body error", ignored);
            }
        }
        HttpResponse httpResponse;
        String bodyString = "{}";
        try {
            httpResponse = CLIENT.execute(request);
            bodyString = EntityUtils.toString(httpResponse.getEntity(), CHARSET);
            logger.info("status={}", httpResponse.getStatusLine().getStatusCode());
            logger.info(bodyString);
            System.out.println("response:"+bodyString);
        } catch (IOException e) {
            logger.error("http request error", e);
        }
        return bodyString;
    }
}
