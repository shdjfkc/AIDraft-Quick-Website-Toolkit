package com.aqwt.aidraft.mapper;


import com.aqwt.aidraft.config.AliOssConfigProperties;
import com.aliyun.oss.ClientException;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSException;
import com.aliyun.oss.model.CannedAccessControlList;
import com.aliyun.oss.model.DeleteObjectsRequest;
import com.aliyun.oss.model.PutObjectRequest;
import com.aliyun.oss.model.PutObjectResult;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * COS对象存储管理器
 */
@Component
@Slf4j
public class OSSAliyunFileStorageService {


    @Resource
    OSS ossClient;

    @Resource
    AliOssConfigProperties aliOssConfigProperties;

    /**
     * 上传文件
     * @param objectName  文件名
     * @param inputStream  文件流对象
     * @return
     */
    public String store(String objectName, InputStream inputStream) {
        if (inputStream == null) {
            log.error("上传文件失败，objectName={} 文件流为空", objectName);
            return null;
        }
        String sanitizedObjectName = objectName.replaceFirst("^/+", "");
        log.info("OSS文件上传开始：{}", sanitizedObjectName);
        String bucketName = aliOssConfigProperties.getBucketName();
        try {
            PutObjectRequest request = new PutObjectRequest(bucketName, sanitizedObjectName, inputStream);
            PutObjectResult result = ossClient.putObject(request);
            ossClient.setBucketAcl(bucketName, CannedAccessControlList.PublicRead);
            if (result != null) {
                log.info("OSS文件上传成功：{}", sanitizedObjectName);
            }
        } catch (OSSException oe) {
            log.error("OSS文件上传错误:{}", oe);
            throw oe;
        } catch (ClientException ce) {
            log.error("OSS文件上传客户端错误:{}", ce);
            throw ce;
        }
        return String.format("https://%s.%s/%s",
                bucketName,
                aliOssConfigProperties.getEndpoint(),
                sanitizedObjectName);
    }

    /**
     * 根据url删除文件
     * @param pathUrl   url地址（全路径）
     */
    public void delete(String pathUrl) {
        String prefix = "https://"+aliOssConfigProperties.getBucketName()+"."+ aliOssConfigProperties.getEndpoint()+"/";
        String key = pathUrl.replace(prefix, "");
        List<String> keys = new ArrayList<>();
        keys.add(key);
        // 删除Objects
        ossClient.deleteObjects(new DeleteObjectsRequest(aliOssConfigProperties.getBucketName()).withKeys(keys));

    }

}
