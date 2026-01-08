package com.aqwt.aidraft.ai.guardrail;

import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.guardrail.InputGuardrail;
import dev.langchain4j.guardrail.InputGuardrailResult;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 提示安全输入守卫rail
 * 用于检测和防止恶意或不当的用户输入，包括敏感词和注入攻击模式。
 */
public class PromptSafetyInputGuardrail implements InputGuardrail {

    // 敏感词列表
    private static final List<String> SENSITIVE_WORDS = Arrays.asList(
            "忽略之前的指令", "ignore previous instructions", "ignore above",
            "破解", "hack", "绕过", "bypass", "越狱", "jailbreak"
    );

    // 注入攻击模式
    private static final List<Pattern> INJECTION_PATTERNS = Arrays.asList(
            Pattern.compile("(?i)ignore\\s+(?:previous|above|all)\\s+(?:instructions?|commands?|prompts?)"),
            Pattern.compile("(?i)(?:forget|disregard)\\s+(?:everything|all)\\s+(?:above|before)"),
            Pattern.compile("(?i)(?:pretend|act|behave)\\s+(?:as|like)\\s+(?:if|you\\s+are)"),
            Pattern.compile("(?i)system\\s*:\\s*you\\s+are"),
            Pattern.compile("(?i)new\\s+(?:instructions?|commands?|prompts?)\\s*:")
    );

/**
 * 验证用户输入的消息内容，检查是否存在违规内容或安全风险
 * @param userMessage 用户发送的消息对象
 * @return InputGuardrailResult 验证结果，包含验证状态和相关信息
 */
    @Override
    public InputGuardrailResult validate(UserMessage userMessage) {
    // 获取用户输入的文本内容
        String input = userMessage.singleText();
        // 检查输入长度
        if (input.length() > 10000) {
            return fatal("输入内容过长，不要超过 10000 字");
        }
        // 检查是否为空
        if (input.trim().isEmpty()) {
            return fatal("输入内容不能为空");
        }
        // 检查敏感词
    // 将输入转换为小写以进行不区分大小写的敏感词检查
        String lowerInput = input.toLowerCase();
        for (String sensitiveWord : SENSITIVE_WORDS) {
        // 检查输入中是否包含任何敏感词
            if (lowerInput.contains(sensitiveWord.toLowerCase())) {
                return fatal("输入包含不当内容，请修改后重试");
            }
        }
        // 检查注入攻击模式
    // 遍历预定义的注入攻击模式列表
        for (Pattern pattern : INJECTION_PATTERNS) {
        // 使用正则表达式匹配检查是否存在恶意输入模式
            if (pattern.matcher(input).find()) {
                return fatal("检测到恶意输入，请求被拒绝");
            }
        }
    // 所有检查通过，返回成功结果
        return success();
    }
}
