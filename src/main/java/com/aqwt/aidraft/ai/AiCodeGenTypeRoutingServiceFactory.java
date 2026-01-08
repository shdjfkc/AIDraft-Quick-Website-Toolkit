package com.aqwt.aidraft.ai;

import com.aqwt.aidraft.utils.SpringContextUtil;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.AiServices;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * AI代码生成类型路由服务工厂
 */
@Slf4j
@Configuration
public class AiCodeGenTypeRoutingServiceFactory implements ApplicationContextAware {

    @Resource(name = "routingChatModelPrototype")
    private ChatModel routingChatModelPrototype;

    private ApplicationContext applicationContext;

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
    }

    /**
     * 创建AI代码生成类型路由服务实例
     */
    public AiCodeGenTypeRoutingService createAiCodeGenTypeRoutingService() {
        // 动态获取多例的路由 ChatModel，支持并发
        ChatModel chatModel = getBean("routingChatModelPrototype", ChatModel.class);
        return AiServices.builder(AiCodeGenTypeRoutingService.class)
                .chatModel(chatModel)
                .build();
    }

    /**
     * 获取 Spring Bean（优先使用注入的 ApplicationContext，如果为 null 则使用 SpringContextUtil）
     */
    private <T> T getBean(String name, Class<T> clazz) {
        if (applicationContext != null) {
            return applicationContext.getBean(name, clazz);
        }
        // 回退到 SpringContextUtil（如果 applicationContext 还未设置）
        return SpringContextUtil.getBean(name, clazz);
    }

    /**
     * 默认提供一个 Bean
     * 注意：此方法在 Spring 容器初始化时调用，直接使用注入的依赖，避免在初始化阶段使用 SpringContextUtil
     */
    @Bean
    public AiCodeGenTypeRoutingService aiCodeGenTypeRoutingService() {
        // 直接使用注入的 routingChatModelPrototype，避免在初始化阶段使用 SpringContextUtil
        return AiServices.builder(AiCodeGenTypeRoutingService.class)
                .chatModel(routingChatModelPrototype)
                .build();
    }
}

