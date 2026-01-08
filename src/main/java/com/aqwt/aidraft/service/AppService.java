package com.aqwt.aidraft.service;

import com.aqwt.aidraft.model.dto.app.AppAddRequest;
import com.aqwt.aidraft.model.dto.app.AppQueryRequest;
import com.aqwt.aidraft.model.entity.User;
import com.aqwt.aidraft.model.vo.AppVO;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;
import com.aqwt.aidraft.model.entity.App;
import reactor.core.publisher.Flux;

import java.io.Serializable;
import java.util.List;

/**
 * 应用 服务层。
 *
 * @author acm
 */

public interface AppService extends IService<App> {


    Long createApp(AppAddRequest appAddRequest, User loginUser);

    public void generateAppScreenshotAsync(Long appId, String appUrl);
    /**
     * 获取应用封装类
     * @param app
     * @return
     */
     AppVO getAppVO(App app);

    /**
     * 构造应用查询条件
     * @param appQueryRequest
     * @return
     */
     QueryWrapper getQueryWrapper(AppQueryRequest appQueryRequest);

    /**
     * 获取应用封装类列表
     * @param appList
     * @return
     */
    List<AppVO> getAppVOList(List<App> appList);

//    /**
//     * 通过对话生成应用代码
//     * @param appId
//     * @param message
//     * @param loginUser
//     * @return
//     */
//    Flux<String> chatToGenCode(Long appId, String message, User loginUser);

    /**
     * 应用部署
     * @param appId
     * @param loginUser
     * @return
     */

    String deployApp(Long appId, User loginUser);

    /**
     * 删除应用, 同时删除关联的代码
     * @param id
     * @return
     */
    boolean removeById(Serializable id);


    /**
     * 应用聊天生成代码（流式）
     *
     * @param appId   应用 ID
     * @param message 用户消息
     * @param loginUser 登录用户
     * @param agent 是否启用 Agent 模式
     * @return 生成的代码流
     */
    Flux<String> chatToGenCode(Long appId, String message, User loginUser, boolean agent);

}
