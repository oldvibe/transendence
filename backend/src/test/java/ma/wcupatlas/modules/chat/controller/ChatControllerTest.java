package ma.wcupatlas.modules.chat.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import ma.wcupatlas.modules.chat.dto.ChatMessageResponse;
import ma.wcupatlas.modules.chat.presence.OnlineUserService;
import ma.wcupatlas.modules.chat.presence.PresenceEvent;
import ma.wcupatlas.modules.chat.presence.PresenceStatus;
import ma.wcupatlas.modules.chat.service.ChatService;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.localization.ApiLanguageResolver;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = ChatController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(ApiLanguageResolver.class)
class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChatService chatService;

    @MockitoBean
    private OnlineUserService onlineUsers;

    @Test
    void globalHistoryReturnsThePaginationShape() throws Exception {
        UUID conversationId = UUID.randomUUID();
        when(chatService.history(any(Pageable.class))).thenReturn(new PageResponse<>(
            List.of(new ChatMessageResponse(
                UUID.randomUUID(),
                conversationId,
                UUID.randomUUID(),
                "Alice",
                "hello atlas",
                OffsetDateTime.parse("2026-06-14T18:00:00Z")
            )),
            0,
            20,
            1,
            1
        ));

        mockMvc.perform(get("/api/v1/chat/global/messages"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].conversationId").value(conversationId.toString()))
            .andExpect(jsonPath("$.content[0].senderName").value("Alice"))
            .andExpect(jsonPath("$.content[0].content").value("hello atlas"))
            .andExpect(jsonPath("$.content[0].createdAt").exists())
            .andExpect(jsonPath("$.page").value(0))
            .andExpect(jsonPath("$.size").value(20))
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void globalHistoryClampsThePageSizeAndPassesThePageThrough() throws Exception {
        when(chatService.history(any(Pageable.class)))
            .thenReturn(new PageResponse<>(List.of(), 2, 100, 0, 0));

        mockMvc.perform(get("/api/v1/chat/global/messages")
                .param("page", "2")
                .param("size", "500"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.page").value(2))
            .andExpect(jsonPath("$.size").value(100));

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(chatService).history(pageable.capture());
        org.assertj.core.api.Assertions.assertThat(pageable.getValue().getPageNumber()).isEqualTo(2);
        org.assertj.core.api.Assertions.assertThat(pageable.getValue().getPageSize()).isEqualTo(100);
    }

    @Test
    void globalOnlineListsConnectedUsers() throws Exception {
        UUID aliceId = UUID.randomUUID();
        when(onlineUsers.onlineUsers())
            .thenReturn(List.of(new PresenceEvent(aliceId, "Alice", PresenceStatus.ONLINE)));

        mockMvc.perform(get("/api/v1/chat/global/online"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].userId").value(aliceId.toString()))
            .andExpect(jsonPath("$[0].status").value("ONLINE"));
    }

    @Test
    void negativePageIs400InTheStandardErrorShape() throws Exception {
        mockMvc.perform(get("/api/v1/chat/global/messages").param("page", "-1"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("INVALID_PAGE"));
    }
}
