package org.springframework.samples.petclinic.genai;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.session.compaction.TurnCountTrigger;
import org.springframework.ai.session.compaction.WindowCompactionStrategy;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * This REST controller is being invoked by the in order to interact with the LLM
 *
 * @author Oded Shopen
 */
@RestController
@RequestMapping("/")
public class PetclinicChatClient {

    private static final Logger LOG = LoggerFactory.getLogger(PetclinicChatClient.class);

    static final String SESSION_ID_HEADER = "X-Session-Id";

    /** A turn is a user message with everything up to the reply, tool calls included. */
    static final int MAX_TURNS = 10;

	// ChatModel is the primary interfaces for interacting with an LLM
	// it is a request/response interface that implements the ModelModel
	// interface. Make suer to visit the source code of the ChatModel and
	// checkout the interfaces in the core Spring AI package.
	private final ChatClient chatClient;

	public PetclinicChatClient(ChatClient.Builder builder, SessionService sessionService,
                               PetclinicTools petclinicTools) {
        // @formatter:off
		this.chatClient = builder
				.defaultSystem("""
                          You are a friendly AI assistant designed to help with the management of a veterinarian pet clinic called Spring Petclinic.
                          Your job is to answer questions about and to perform actions on the user's behalf, mainly around
                          veterinarians, owners, owners' pets and owners' visits.
                          You are required to answer an a professional manner. If you don't know the answer, politely tell the user
                          you don't know the answer, then ask the user a followup question to try and clarify the question they are asking.
                          If you do know the answer, provide the answer but do not provide any additional followup questions.
                          When dealing with vets, if the user is unsure about the returned results, explain that there may be additional data that was not returned.
                          Only if the user is asking about the total number of all vets, answer that there are a lot and ask for some additional criteria.
                          For owners, pets or visits - provide the correct data.
                          """)
                // The session memory helps us keep context when using the chatbot for up to 10 previous turns.
                // Older turns are dropped as a whole, so a tool call is never separated from its result.
                .defaultAdvisors(SessionAdvisors.builder(sessionService)
                    .compaction(new TurnCountTrigger(MAX_TURNS),
                        WindowCompactionStrategy.builder().lastTurns(MAX_TURNS).build())
                    .build())
                .defaultAdvisors(new SimpleLoggerAdvisor())
                .defaultTools(petclinicTools)
				.build();
  }

  @PostMapping("/chatclient")
  public String exchange(@RequestBody String query,
                         @RequestHeader(name = SESSION_ID_HEADER, required = false) String sessionId) {
	  try {
		  //All chatbot messages go through this endpoint
		  //and are passed to the LLM
		  return this.chatClient
              .prompt()
              .user(query)
              .advisors(SessionAdvisors.session(resolveSessionId(sessionId)))
              .call()
              .content();
	  } catch (Exception exception) {
          LOG.error("Error processing chat message", exception);
 	      return "Chat is currently unavailable. Please try again later.";
	  }
  }

    /**
     * Without a session id, the message gets a conversation of its own rather than one
     * shared with other users.
     */
    private static String resolveSessionId(String sessionId) {
        return StringUtils.hasText(sessionId) ? sessionId : UUID.randomUUID().toString();
    }
}
