package com.aqwt.aidraft.core.handler;


import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.aqwt.aidraft.ai.model.message.*;
import com.aqwt.aidraft.ai.tools.BaseTool;
import com.aqwt.aidraft.ai.tools.ToolManager;

import com.aqwt.aidraft.model.enums.ChatHistoryMessageTypeEnum;
import com.aqwt.aidraft.service.ChatHistoryService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import com.aqwt.aidraft.model.entity.User;

import java.util.HashSet;
import java.util.Set;

/**
 * JSON 消息流处理器
 * 处理 VUE_PROJECT 类型的复杂流式响应，包含工具调用信息
 */
@Slf4j
@Component
public class JsonMessageStreamHandler {

    @Resource
    private ToolManager toolManager;




    /**
     * 处理 TokenStream（VUE_PROJECT）
     * 解析 JSON 消息并重组为完整的响应格式
     *
     * @param originFlux         原始流
     * @param chatHistoryService 聊天历史服务
     * @param appId              应用ID
     * @param loginUser          登录用户
     * @return 处理后的流
     */
    public Flux<String> handle(Flux<String> originFlux,
                               ChatHistoryService chatHistoryService,
                               long appId, User loginUser) {
        // 收集数据用于生成后端记忆格式
        StringBuilder chatHistoryStringBuilder = new StringBuilder();
        // 用于跟踪已经见过的工具ID，判断是否是第一次调用
        Set<String> seenToolIds = new HashSet<>();
        return originFlux
                .map(chunk -> {
                    try {
                        // 解析每个 JSON 消息块
                        return handleJsonMessageChunk(chunk, chatHistoryStringBuilder, seenToolIds);
                    } catch (Exception e) {
                        // 单个块处理失败不影响整个流，记录日志并返回空字符串
                        log.warn("处理 JSON 消息块时发生异常，跳过该块: {}", e.getMessage());
                        return "";
                    }
                })
                .filter(StrUtil::isNotEmpty) // 过滤空字串
                .onErrorContinue((error, obj) -> {
                    // 继续处理后续数据，不中断流
                    log.warn("流处理过程中发生错误，继续处理: {}", error.getMessage());
                })
                .doOnComplete(() -> {
                    // 流式响应完成后，添加 AI 消息到对话历史
                    String aiResponse = chatHistoryStringBuilder.toString();
                    if (StrUtil.isNotBlank(aiResponse)) {
                        chatHistoryService.addChatMessage(appId, aiResponse, ChatHistoryMessageTypeEnum.AI.getValue(), loginUser.getId());
                    }
                })
                .doOnError(error -> {
                    // 如果AI回复失败，也要记录错误消息
                    log.error("流处理发生严重错误", error);
                    String errorMessage = "AI回复失败: " + error.getMessage();
                    chatHistoryService.addChatMessage(appId, errorMessage, ChatHistoryMessageTypeEnum.AI.getValue(), loginUser.getId());
                });
    }

    /**
     * 解析并收集 TokenStream 数据
     */
    private String handleJsonMessageChunk(String chunk, StringBuilder chatHistoryStringBuilder, Set<String> seenToolIds) {
        // 检查输入是否有效
        if (StrUtil.isBlank(chunk)) {
            return "";
        }
        
        try {
            // 验证是否为有效的 JSON 格式
            if (!JSONUtil.isTypeJSON(chunk)) {
                log.debug("收到非 JSON 格式的数据块，跳过: {}", chunk.length() > 100 ? chunk.substring(0, 100) + "..." : chunk);
                return "";
            }
            
            // 解析 JSON
            StreamMessage streamMessage = JSONUtil.toBean(chunk, StreamMessage.class);
            if (streamMessage == null || streamMessage.getType() == null) {
                log.warn("解析后的 StreamMessage 为空或类型为空，跳过该块");
                return "";
            }
            
            StreamMessageTypeEnum typeEnum = StreamMessageTypeEnum.getEnumByValue(streamMessage.getType());
            if (typeEnum == null) {
                log.warn("未知的消息类型: {}", streamMessage.getType());
                return "";
            }
            
            switch (typeEnum) {
                case AI_RESPONSE -> {
                    AiResponseMessage aiMessage = JSONUtil.toBean(chunk, AiResponseMessage.class);
                    if (aiMessage == null || aiMessage.getData() == null) {
                        return "";
                    }
                    String data = aiMessage.getData();
                    // 直接拼接响应
                    chatHistoryStringBuilder.append(data);
                    return data;
                }
                case TOOL_REQUEST -> {
                    ToolRequestMessage toolRequestMessage = JSONUtil.toBean(chunk, ToolRequestMessage.class);
                    if (toolRequestMessage == null) {
                        return "";
                    }
                    String toolId = toolRequestMessage.getId();
                    String toolName = toolRequestMessage.getName();
                    // 检查是否是第一次看到这个工具 ID
                    if (toolId != null && !seenToolIds.contains(toolId)) {
                        // 第一次调用这个工具，记录 ID 并返回工具信息
                        seenToolIds.add(toolId);
                        // 根据工具名称获取工具实例
                        BaseTool tool = toolManager.getTool(toolName);
                        if (tool == null) {
                            log.warn("未找到工具: {}", toolName);
                            return "";
                        }
                        // 返回格式化的工具调用信息
                        return tool.generateToolRequestResponse();
                    } else {
                        // 不是第一次调用这个工具，直接返回空
                        return "";
                    }
                }
                case TOOL_EXECUTED -> {
                    ToolExecutedMessage toolExecutedMessage = JSONUtil.toBean(chunk, ToolExecutedMessage.class);
                    if (toolExecutedMessage == null) {
                        return "";
                    }
                    String toolName = toolExecutedMessage.getName();
                    String arguments = toolExecutedMessage.getArguments();
                    if (StrUtil.isBlank(arguments)) {
                        return "";
                    }
                    JSONObject jsonObject = JSONUtil.parseObj(arguments);
                    // 根据工具名称获取工具实例并生成相应的结果格式
                    BaseTool tool = toolManager.getTool(toolName);
                    if (tool == null) {
                        log.warn("未找到工具: {}", toolName);
                        return "";
                    }
                    String result = tool.generateToolExecutedResult(jsonObject);
                    // 输出前端和要持久化的内容
                    String output = String.format("\n\n%s\n\n", result);
                    chatHistoryStringBuilder.append(output);
                    return output;
                }

                default -> {
                    log.error("不支持的消息类型: {}", typeEnum);
                    return "";
                }
            }
        } catch (Exception e) {
            // JSON 解析失败，可能是流式传输中的不完整片段，记录日志但不中断流
            log.warn("JSON 解析失败，跳过该数据块。错误: {}, 数据: {}", 
                    e.getMessage(), 
                    chunk.length() > 200 ? chunk.substring(0, 200) + "..." : chunk);
            return "";
        }
    }
}
