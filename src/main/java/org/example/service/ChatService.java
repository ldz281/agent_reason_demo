package org.example.service;

import io.agentscope.core.ReActAgent;
import io.agentscope.core.hook.Hook;
import io.agentscope.core.hook.HookEvent;
import io.agentscope.core.hook.PostActingEvent;
import io.agentscope.core.hook.PostCallEvent;
import io.agentscope.core.hook.PostReasoningEvent;
import io.agentscope.core.hook.PreActingEvent;
import io.agentscope.core.hook.PreCallEvent;
import io.agentscope.core.hook.PreReasoningEvent;
import io.agentscope.core.memory.InMemoryMemory;
import io.agentscope.core.message.ContentBlock;
import io.agentscope.core.message.Msg;
import io.agentscope.core.message.MsgRole;
import io.agentscope.core.message.ToolResultBlock;
import io.agentscope.core.message.ToolUseBlock;
import io.agentscope.core.model.ChatUsage;
import io.agentscope.core.model.OpenAIChatModel;
import io.agentscope.core.plan.PlanNotebook;
import io.agentscope.core.tool.Toolkit;
import lombok.extern.slf4j.Slf4j;
import org.example.dto.chat.ChatRequest;
import org.example.tool.ToolSet;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
public class ChatService {
    InMemoryMemory inMemoryMemory = new InMemoryMemory();
    ConcurrentHashMap<String, ReActAgent> agentMap = new ConcurrentHashMap<>();

    public Flux<String> chat(ChatRequest request) {
        return Flux.defer(() -> buildAgent(request.getSessionId())).flatMap(agent -> {
            Msg msg = Msg.builder().role(MsgRole.USER).textContent(request.getQuery()).build();
            return agent.call(msg);
        }).map(msg -> {
            log.info("response:");
            logMsg(msg);
           return msg.getTextContent();
        }).doFinally(s -> log.info("对话完成"));
    }

    private @NonNull Flux<ReActAgent> buildAgent(String sessionId) {
        ReActAgent agent = agentMap.get(sessionId);
        if (agent == null) {

            Toolkit toolkit = new Toolkit();
            toolkit.registerTool(new ToolSet());
            PlanNotebook planNotebook = PlanNotebook.builder()
                    .needUserConfirm(true)
                    .build();

            // Create hook to visualize plan changes
            Hook planVisualizationHook = getHook();

            agent = ReActAgent.builder().name("Assistant").sysPrompt("""
                            你是一个会议室预订助手。use function call to get the local time
                            """)
                    .model(OpenAIChatModel
                            .builder()
                            .modelName("qwen-max")
                            .baseUrl("https://dashscope.aliyuncs.com/compatible-mode/v1")
                            .apiKey(System.getenv("APIKEY"))
                            .build())
                    .planNotebook(planNotebook)
                    .hook(planVisualizationHook)
                    .memory(inMemoryMemory)
                    .toolkit(toolkit)
                    .build();
        }

        return Flux.just(agent);
    }

    private @NonNull Hook getHook() {
        return new Hook() {
            @Override
            public <T extends HookEvent> Mono<T> onEvent(T event) {
                log.info("Plan Event:{}", event.getType());
                if (event instanceof PreCallEvent preCallEvent) {
                    List<Msg> inputMsg = preCallEvent.getInputMessages();
                    for (Msg msg : inputMsg) {
                        logMsg(msg);
                    }
                }

                if (event instanceof PostCallEvent postCallEvent) {
                    logMsg(postCallEvent.getFinalMessage());

//                    log.info("所有的消息 <<<<<<<<<<<<<<<<<<<<<<< start");
//                    List<Msg> allMsg = postCallEvent.getMemory().getMessages();
//                    for (Msg msg : allMsg) {
//                        logMsg(msg);
//                    }
//                    log.info("所有的消息 <<<<<<<<<<<<<<<<<<<<<<< end");
                }

                if (event instanceof PreReasoningEvent preReasoningEvent) {
                    List<Msg> inputMessages = preReasoningEvent.getInputMessages();
                    for (Msg msg : inputMessages) {
                        logMsg(msg);
                    }
                }

                if (event instanceof PostReasoningEvent postReasoningEvent) {
                    Msg inputMsg = postReasoningEvent.getReasoningMessage();
                    logMsg(inputMsg);
                }

                if (event instanceof PreActingEvent preActingEvent) {
                    ToolUseBlock toolUseBlock = preActingEvent.getToolUse();
                    log.info("[工具调用] {} {} {}", toolUseBlock.getId(), toolUseBlock.getName(), toolUseBlock.getContent());
                }

                if (event instanceof PostActingEvent postActingEvent) {
                    ToolResultBlock toolResultBlock = postActingEvent.getToolResult();
                    log.info("[工具调用结果] {} {} {}", toolResultBlock.getId(), toolResultBlock.getName(), toolResultBlock.getOutput());
                }

                return Mono.just(event);
            }
        };
    }

    private static void logMsg(Msg msg) {
        log.info("msg -> id;{} name;{} content:{}", msg.getId(), msg.getName(), msg.getTextContent());
        List<ContentBlock> blockList = msg.getContent();
        for (ContentBlock block : blockList) {
            if (block instanceof ToolUseBlock toolUseBlock) {
                log.info("toolUse:{} {} {}", toolUseBlock.getId(), toolUseBlock.getName(), toolUseBlock.getInput());
            }
            if (block instanceof ToolResultBlock toolResult) {
                log.info("toolResult:{} {} {}", toolResult.getId(), toolResult.getName(), toolResult.getOutput());
            }
        }

        ChatUsage usage = msg.getChatUsage();
        if (usage != null) {
            log.info("usage:{} {} {} ", usage.getTime(), usage.getInputTokens(), usage.getOutputTokens());
        }
    }

}
