package com.todo.ai.mcp;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.mcp.McpToolFilter;
import org.springframework.ai.mcp.ToolContextToMcpMetaConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Set;

/**
 * 외부 MCP 서버(날씨)를 챗봇 도구로 쓸 때의 안전장치. Spring AI 기본값은 둘 다 위험해서 직접 지정
 *
 * 1) 도구 허용 목록: 기본값은 서버가 주는 도구를 "전부" LLM에 노출.
 *    지금 연결한 게이트웨이는 질문 하나로 수천 개 도구를 골라 실행하는 ask_pipeworx 같은 도구도 줌
 *    → 우리가 검토한 도구 이름만 허용 (mcp.allowed-tools)
 *
 * 2) ToolContext 전송 차단: 기본값(defaultConverter)은 ToolContext 전체를 MCP 요청의 _meta로 "외부 서버에 전송".
 *    우리 ToolContext에는 userId, 이번 대화에서 바뀐 할일이 들어 있음 → 아무것도 보내지 않는 noOp
 */
@Slf4j
@Configuration
public class McpConfig {

    @Bean
    public McpToolFilter mcpToolFilter(@Value("${mcp.allowed-tools:}") Set<String> allowedTools) {  //프로퍼티스에 mcp허용에 적은 것들을 허용
        return (connection, tool) -> {
            boolean allowed = allowedTools.contains(tool.name());   //tool은 mcp에 있는 전체 tool을 순회
            log.info("MCP 도구 {}: {} ({})", allowed ? "허용" : "차단", tool.name(), connection.clientInfo().name());
            return allowed;
        };
    }

    //외부 mcp 서버에 toolcontext정보를 보내지 않고 tooluse에서만 toolcontext정보를 보내게 함
    //toolcontext가 chatturn인데 이건 유저 아이디랑 여러가지가 들어있는데 이 toolcontext는 tool호출이나, mcptool 호출할때 요청해야 하는 곳으로 보내는데
    //mcp는 외부 서버라서 굳이 보낼 필요가 없어서 bean등록함, 즉 외부 mcp를 사용하면 ToolContextToMcpMetaConverter을 빈으로 등록하는게 좋음
    @Bean
    public ToolContextToMcpMetaConverter mcpMetaConverter() {
        return ToolContextToMcpMetaConverter.noOp();
    }
}
