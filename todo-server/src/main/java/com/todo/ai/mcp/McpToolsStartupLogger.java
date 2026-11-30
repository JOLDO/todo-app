package com.todo.ai.mcp;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Arrays;

// 앱 시작 직후 MCP 도구 목록을 한 번 불러와서 실제로 LLM에 노출되는 도구를 로그로 확인 (첫 채팅 지연도 줄어듦)
@Slf4j
@Component
@RequiredArgsConstructor
public class McpToolsStartupLogger {

    private final ObjectProvider<SyncMcpToolCallbackProvider> mcpTools;

    @EventListener(ApplicationReadyEvent.class) //앱이 다 뜨고 요청을 받을 준비 완료, @EventListener와 같은 방식
    public void logTools() {
        mcpTools.ifAvailable(provider -> {  //mcp툴들이 가능하다면, provider는 properties의 mcp의 url/endpoint을 적어줘야만 그 mcp를 읽어올수 있다.
            try {
                var definitions = Arrays.stream(provider.getToolCallbacks())
                        .map(ToolCallback::getToolDefinition)
                        .toList();  //mcp의 tool 설명서리스트, properties의 mcp.allowed-tools에서 허용한 open_meteo_forecast,open_meteo_geocode이 2개가 리스트에 들어감
                log.info("챗봇에 노출되는 MCP 도구 {}개: {}", definitions.size(),
                        definitions.stream().map(d -> d.name()).toList());
                // 외부 서버가 도구 설명/스키마가 바뀔 수 있으므로 시작할 때마다 기록 (확인용)
                //d.inputSchema() -> tool을 부를 때 넣어야 하는 값의 구조
                //예) MCP 도구 스키마 open_meteo_forecast:
                // {"type":"object","properties":{"latitude":{"type":"number"},"longitude":{"type":"number"},...},"required":["latitude","longitude"]}
                //TodoTools로 치면 @ToolParam으로 적은 파라미터 목록이 이 스키마
                definitions.forEach(d -> log.info("MCP 도구 스키마 {}: {}", d.name(), d.inputSchema()));
            } catch (RuntimeException e) {
                // MCP 서버가 죽어 있어도 앱은 떠야 함 (날씨 없이 할일 기능은 동작)
                log.warn("MCP 도구 목록을 가져오지 못했습니다: {}", e.getMessage());
            }
        });
    }
}
