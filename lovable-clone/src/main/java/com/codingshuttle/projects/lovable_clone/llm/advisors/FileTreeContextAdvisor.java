package com.codingshuttle.projects.lovable_clone.llm.advisors;

import com.codingshuttle.projects.lovable_clone.dto.project.FileNode;
import com.codingshuttle.projects.lovable_clone.service.ProjectFileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisor;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisorChain;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class FileTreeContextAdvisor implements StreamAdvisor
{
    private final ProjectFileService projectFileService;

    @Override
    public Flux<ChatClientResponse> adviseStream(ChatClientRequest request, StreamAdvisorChain streamAdvisorChain)
    {
//          1. Extract context from the incoming request.
        Map<String,Object> context = request.context();

//          2. Retrieve the projectId from the context.
        Long projectId = Long.parseLong(context.getOrDefault("projectId", 0).toString());

//          3. Augment the existing request with the project file tree.
        ChatClientRequest augmentedChatClientRequest = augmentRequestWithFileTree(request, projectId);

//          4. Forward the modified request to the next advisor in the chain.
        return  streamAdvisorChain.nextStream(augmentedChatClientRequest);
    }

    private ChatClientRequest augmentRequestWithFileTree(ChatClientRequest request, Long projectId)
    {
        // 1. Extract all existing messages from the incoming prompt.
        List<Message> incomingMessages = request.prompt().getInstructions();

        // 2. Extract the original system message.
        Message systemMessage = incomingMessages.stream()
                .filter(m -> m.getMessageType() == MessageType.SYSTEM)
                .findFirst()
                .orElse(null);

        // 3. Collect all non-system messages to preserve the conversation history.
        List<Message> userMessages = incomingMessages.stream()
                .filter(m -> m.getMessageType() != MessageType.SYSTEM)
                .toList();

        // 4. Create a new list to hold the combined messages.
        List<Message> allMessages = new ArrayList<>();

        // 5. Add the original system message first, if available.
        if (systemMessage != null)
        {
            allMessages.add(systemMessage);
        }

        // 6. Fetch the project's file tree using the project ID.
        List<FileNode> fileTree = projectFileService.getFileTree(projectId);

        // 7. Convert the file tree into a context string.
        String fileTreeContext = "\n\n ---- FILE_TREE ----\n" + fileTree.toString();

        // 8. Add the file tree as an additional system message.
        allMessages.add(new SystemMessage(fileTreeContext));

        // 9. Add all original non-system messages, preserving conversation history.
        allMessages.addAll(userMessages);

        // 10. Create a new Prompt with the combined messages and original prompt options.
        // 11. Build and return the modified ChatClientRequest.
        return request
                .mutate()
                .prompt(new Prompt(allMessages, request.prompt().getOptions()))
                .build();
    }

    @Override
    public String getName() {
        return "FileTreeContextAdvisor";
    }

    @Override
    public int getOrder() {
        return 0;
    }
}
