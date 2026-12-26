package org.springframework.samples.petclinic.genai;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.samples.petclinic.genai.dto.OwnerDetails;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies which conversation history {@link PetclinicChatClient} sends to the LLM.
 */
class PetclinicChatClientTests {

    private final ScriptedChatModel chatModel = new ScriptedChatModel();

    private final AIDataProvider aiDataProvider = mock(AIDataProvider.class);

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        PetclinicChatClient chatClient = new PetclinicChatClient(ChatClient.builder(chatModel),
            new AIBeanConfiguration().sessionService(), new PetclinicTools(aiDataProvider));
        mockMvc = MockMvcBuilders.standaloneSetup(chatClient).build();
    }

    @Test
    void sendsThePreviousTurnsOfTheSession() throws Exception {
        chat("session-1", "Is there an owner named Betty?", "Yes, Betty Davis.");
        chat("session-1", "Where does she live?", "In Sun Prairie.");

        assertThat(lastConversation())
            .containsExactly("Is there an owner named Betty?", "Yes, Betty Davis.", "Where does she live?");
    }

    @Test
    void keepsSessionsApart() throws Exception {
        chat("session-1", "My name is Betty", "Hello Betty");
        chat("session-2", "What is my name?", "I don't know");
        assertThat(lastConversation()).containsExactly("What is my name?");

        chat("session-1", "What is my name?", "Betty");
        assertThat(lastConversation()).containsExactly("My name is Betty", "Hello Betty", "What is my name?");
    }

    @Test
    void doesNotShareTheHistoryOfRequestsWithoutSessionId() throws Exception {
        chat(null, "My name is Betty", "Hello Betty");
        chat(null, "What is my name?", "I don't know");
        assertThat(lastConversation()).containsExactly("What is my name?");

        chat(" ", "And now?", "I still don't know");
        assertThat(lastConversation()).containsExactly("And now?");
    }

    @Test
    void sendsAtMostTheLastTenTurns() throws Exception {
        for (int turn = 1; turn <= 12; turn++) {
            chat("session-1", "question " + turn, "answer " + turn);
        }

        chat("session-1", "question 13", "answer 13");

        assertThat(lastConversation()).containsExactlyElementsOf(Stream.concat(
            IntStream.rangeClosed(3, 12).boxed().flatMap(turn -> Stream.of("question " + turn, "answer " + turn)),
            Stream.of("question 13")).toList());
    }

    @Test
    void keepsToolCallsAndTheirResultsInTheHistory() throws Exception {
        given(aiDataProvider.getAllOwners()).willReturn(List.of(
            new OwnerDetails(2, "Betty", "Davis", "638 Cardinal Ave.", "Sun Prairie", "6085551749", List.of())));
        chatModel.willCallTool("listOwners");

        chat("session-1", "List the owners", "Betty Davis");

        verify(aiDataProvider).getAllOwners();
        assertThat(chatModel.prompts).hasSize(2);
        assertThat(lastConversationTypes())
            .containsExactly(MessageType.USER, MessageType.ASSISTANT, MessageType.TOOL);

        chat("session-1", "Thanks", "You're welcome");

        assertThat(lastConversationTypes()).containsExactly(MessageType.USER, MessageType.ASSISTANT,
            MessageType.TOOL, MessageType.ASSISTANT, MessageType.USER);
    }

    private void chat(String sessionId, String question, String answer) throws Exception {
        chatModel.willAnswer(answer);
        MockHttpServletRequestBuilder request = post("/chatclient").content(question);
        if (sessionId != null) {
            request.header("X-Session-Id", sessionId);
        }
        mockMvc.perform(request).andExpect(status().isOk()).andExpect(content().string(answer));
    }

    private List<String> lastConversation() {
        return lastMessages().map(Message::getText).toList();
    }

    private List<MessageType> lastConversationTypes() {
        return lastMessages().map(Message::getMessageType).toList();
    }

    /** The messages of the last prompt, without the system prompt. */
    private Stream<Message> lastMessages() {
        return chatModel.prompts.get(chatModel.prompts.size() - 1)
            .getInstructions()
            .stream()
            .filter(message -> message.getMessageType() != MessageType.SYSTEM);
    }

    /** Answers each prompt with the next scripted reply and keeps the prompts it got. */
    private static class ScriptedChatModel implements ChatModel {

        private final Deque<AssistantMessage> replies = new ArrayDeque<>();

        private final List<Prompt> prompts = new ArrayList<>();

        void willAnswer(String text) {
            replies.add(new AssistantMessage(text));
        }

        void willCallTool(String name) {
            replies.add(AssistantMessage.builder()
                .content("")
                .toolCalls(List.of(new AssistantMessage.ToolCall("call-1", "function", name, "{}")))
                .build());
        }

        @Override
        public ChatResponse call(Prompt prompt) {
            prompts.add(prompt);
            return new ChatResponse(List.of(new Generation(replies.remove())));
        }

        @Override
        public ChatOptions getOptions() {
            return ToolCallingChatOptions.builder().build();
        }

    }

}
