package br.com.bancoelas.service;

import br.com.bancoelas.dto.ChatRequest;
import br.com.bancoelas.dto.ChatResponse;
import br.com.bancoelas.model.PerfilUsuario;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** ChatClient "mockado": os testes não chamam o Groq. */
class ChatServiceTest {

    private static final ContextoAcesso MARIA = new ContextoAcesso("maria@bancoelas.com", PerfilUsuario.CLIENTE, 1L);
    private static final ChatRequest PERGUNTA = new ChatRequest("conversa-1", "O que é o golpe do falso parente?");

    private final FabricaFerramentasElo fabrica = mock(FabricaFerramentasElo.class);

    @Test
    @DisplayName("Sem GROQ_API_KEY responde com mensagem amigável e não chama o modelo")
    void semChave() {
        ChatClient chatClient = mock(ChatClient.class);

        ChatResponse resposta = new ChatService(chatClient, fabrica, "").conversar(PERGUNTA, MARIA);

        assertThat(resposta.resposta()).isEqualTo(ChatService.MENSAGEM_SEM_CHAVE);
        verifyNoInteractions(chatClient);
    }

    @Test
    @DisplayName("Devolve a resposta da Elô com o mesmo conversaId")
    void responde() {
        ChatClient chatClient = mock(ChatClient.class, RETURNS_DEEP_STUBS);
        when(chatClient.prompt().user(any(String.class)).tools(any()).advisors(any(java.util.function.Consumer.class))
                .call().content()).thenReturn("Oi! Sou a Elô.");

        ChatResponse resposta = new ChatService(chatClient, fabrica, "chave").conversar(PERGUNTA, MARIA);

        assertThat(resposta.conversaId()).isEqualTo("conversa-1");
        assertThat(resposta.resposta()).isEqualTo("Oi! Sou a Elô.");
    }

    @Test
    @DisplayName("Groq fora do ar: mensagem amigável em vez de erro 500")
    void foraDoAr() {
        ChatClient chatClient = mock(ChatClient.class);
        when(chatClient.prompt()).thenThrow(new RuntimeException("timeout"));

        ChatResponse resposta = new ChatService(chatClient, fabrica, "chave").conversar(PERGUNTA, MARIA);

        assertThat(resposta.resposta()).isEqualTo(ChatService.MENSAGEM_INDISPONIVEL);
    }

    @Test
    @DisplayName("A personalidade orienta sobre golpe, MED do Pix e nunca pede senha")
    void personalidade() {
        assertThat(ChatService.SYSTEM_PROMPT)
                .contains("Elô", "MED", "80 dias", "Estou sofrendo um golpe", "NUNCA peça senhas", "Foi você");
    }
}
