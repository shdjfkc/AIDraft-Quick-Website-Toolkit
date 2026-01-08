package com.aqwt.aidraft.service;

public interface ScreenshotService {

    /**
     * 生成并上传网页截图
     * @param webUrl 网页 URL
     * @return 截图在 COS 上的 URL
     */
    public String generateAndUploadScreenshot(String webUrl);
}
