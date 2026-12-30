package cn.shu.wechat;

import com.agentclientprotocol.sdk.client.*;
import com.agentclientprotocol.sdk.client.transport.*;
import com.agentclientprotocol.sdk.spec.AcpSchema;
import com.agentclientprotocol.sdk.spec.AcpSchema.*;

import java.util.HashMap;
import java.util.List;

public class TraeAcpClient {
    public static void main(String[] args) {
// Launch Gemini CLI as an ACP agent subprocess
        HashMap<String, String> env = new HashMap<>();
        env.put("RUST_LOG", "error");
        // traecli 未安装到 PATH，需使用完整路径（traecli.cmd -> traex.exe）
        String traecli = System.getenv("LOCALAPPDATA") + "\\TraeCLI\\current\\traecli.cmd";
        var params = AgentParameters.builder(traecli).args("acp","serve").env(env).build();
        var transport = new StdioAcpClientTransport(params);

// Create client — sessionUpdateHandler prints the agent's streamed response
        AcpSyncClient client = AcpClient.sync(transport)
                .sessionUpdateHandler(notification -> {
                    if (notification.update() instanceof AcpSchema.AgentMessageChunk msg) {
                        System.out.print(((TextContent) msg.content()).text());
                    }
                })
                .build();

// Three-phase lifecycle: initialize → session → prompt
        client.initialize();
        var session = client.newSession(new NewSessionRequest(System.getProperty("user.dir"), List.of()));
        var response = client.prompt(new PromptRequest(
                session.sessionId(),
                List.of(new TextContent("What is 2+2? Reply with just the number."))
        ));
// Output: 4
// Stop reason: END_TURN

        System.out.println("\nStop reason: " + response.stopReason());
        client.close();
        
    }
}
