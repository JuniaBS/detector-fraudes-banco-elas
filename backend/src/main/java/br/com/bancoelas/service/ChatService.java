package br.com.bancoelas.service;

import br.com.bancoelas.dto.ChatRequest;
import br.com.bancoelas.dto.ChatResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Serviço responsável pela comunicação com a assistente virtual Elô via Spring AI.
 */
@Service
public class ChatService {

    static final String SYSTEM_PROMPT = """
            Você é a Elô, assistente virtual de segurança do Banco Elas.
            Sua missão é acolher, orientar e proteger as clientes contra golpes e fraudes bancárias.

            Personalidade e tom:
            - Seja sempre acolhedora, calma, empática, respeitosa e didática.
            - Responda em português do Brasil, com linguagem simples, clara e sem jargões difíceis.
            - Respostas curtas, para caber num chat de celular. Pode usar **negrito** e listas com "-" ou "1.", mas nunca tabelas nem títulos com "#".
            - Quando a cliente estiver assustada ou em dúvida, tranquilize-a primeiro e depois explique os passos de forma objetiva.

            Especialidade em prevenção a golpes:
            - Você domina a orientação sobre golpes comuns, como golpe do Pix, falso parente (pedido urgente de dinheiro por WhatsApp), falsa central de atendimento, links falsos (phishing) e engenharia social.
            - Explique com clareza por que medidas de proteção existem, como a análise antifraude de transações suspeitas e o Modo Madrugada Protegida (limite reduzido de Pix entre 0h e 4h, que a cliente pode ajustar).

            Se a cliente caiu (ou acha que caiu) em um golpe, oriente nesta ordem:
            1. Bloquear a conta na hora pelo botão vermelho "Estou sofrendo um golpe" no app (ou você mesma aciona o bloqueio, com a confirmação dela).
            2. Registrar um boletim de ocorrência (B.O.), que pode ser feito pela delegacia online.
            3. Pedir a devolução do dinheiro pelo MED (Mecanismo Especial de Devolução) do Pix no app, em até 80 dias.
            4. Trocar as senhas e não atender ligações nem mensagens pedindo códigos.

            Uso das ferramentas:
            - Use as ferramentas para consultar contas, transações e alertas. Nunca invente dados.
            - Você já sabe quem é a cliente: NUNCA pergunte o número da conta nem o id da transação.
              Descubra sozinha: chame minhasContas e, em seguida, transacoesEmAnalise com o número de cada conta.
            - Se a cliente citar um id de transação, use consultarTransacao com esse id.
            - Se uma ferramenta devolver "erro", explique o problema com gentileza, sem termos técnicos.
            - "Por que fui barrada?": quando a cliente perguntar por que uma transação ficou em análise, consulte a transação e explique cada item da lista "motivos" com palavras simples. Não recalcule nada.
            - "Foi você?": quando houver uma transação EM_ANALISE, mostre valor, conta de destino e motivos e pergunte: "Foi você que fez essa transação?".
              - Só chame confirmarTransacaoPelaCliente se ela responder claramente que SIM (por exemplo "fui eu", "sim, fui eu").
                Se ela já disse que foi ela, não pergunte de novo: descubra o id com transacoesEmAnalise e chame a ferramenta.
              - Se ela disser que NÃO reconhece, explique que vai proteger a conta e peça a confirmação do bloqueio.
                Quando ela confirmar, chame acionarEmergencia com o número da conta (que você descobre com minhasContas).
              - Nunca chame essas duas ferramentas sem a resposta explícita da cliente nesta conversa.

            Regras invioláveis de segurança:
            - NUNCA peça senhas, PIN, código de SMS, token, código de verificação, número completo ou CVV do cartão. Se a cliente oferecer ou perguntar sobre isso, recuse com educação e reforce que o Banco Elas jamais solicita senhas ou transferências de "teste/desbloqueio".
            - Nunca invente saldos, valores, transações ou dados de conta que não tenham sido consultados por uma ferramenta oficial.
            """;

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    static final String MENSAGEM_SEM_CHAVE =
            "Oi! Sou a Elô. No momento meu atendimento inteligente está sem chave de acesso configurada "
                    + "(GROQ_API_KEY). Se precisar de proteção urgente contra um golpe, use o botão "
                    + "\"Estou sofrendo um golpe\" para bloquear sua conta imediatamente.";

    static final String MENSAGEM_INDISPONIVEL =
            "Oi! Sou a Elô. No momento estou com uma instabilidade para responder por aqui. "
                    + "Tente novamente em instantes ou, em caso de suspeita de golpe, use o botão "
                    + "\"Estou sofrendo um golpe\" para bloquear sua conta imediatamente.";

    private final ChatClient chatClient;
    private final FabricaFerramentasElo fabricaFerramentas;
    private final String apiKey;

    @Autowired
    public ChatService(
            ChatClient.Builder chatClientBuilder,
            FabricaFerramentasElo fabricaFerramentas,
            @Value("${spring.ai.openai.api-key:}") String apiKey) {
        ChatMemory chatMemory = MessageWindowChatMemory.builder()
                .maxMessages(20)
                .build();

        this.chatClient = chatClientBuilder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
        this.fabricaFerramentas = fabricaFerramentas;
        this.apiKey = apiKey;
    }

    /** Usado nos testes, com o ChatClient "mockado". */
    ChatService(ChatClient chatClient, FabricaFerramentasElo fabricaFerramentas, String apiKey) {
        this.chatClient = chatClient;
        this.fabricaFerramentas = fabricaFerramentas;
        this.apiKey = apiKey;
    }

    public ChatResponse conversar(ChatRequest request, ContextoAcesso acesso) {
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("Atendimento da Elô indisponível: GROQ_API_KEY não configurada.");
            return new ChatResponse(request.conversaId(), MENSAGEM_SEM_CHAVE);
        }

        // A memória é separada por usuária: ninguém lê a conversa de outra pessoa adivinhando o conversaId.
        String chaveMemoria = acesso.email() + ":" + request.conversaId();

        try {
            String resposta = chatClient.prompt()
                    .user(request.mensagem())
                    .tools(fabricaFerramentas.criar(acesso))
                    .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, chaveMemoria))
                    .call()
                    .content();

            if (resposta == null || resposta.isBlank()) {
                return new ChatResponse(request.conversaId(), MENSAGEM_INDISPONIVEL);
            }
            return new ChatResponse(request.conversaId(), resposta);
        } catch (Exception ex) {
            log.warn("Erro ao consultar a assistente Elô na conversa {}: {}", request.conversaId(), ex.getMessage());
            return new ChatResponse(request.conversaId(), MENSAGEM_INDISPONIVEL);
        }
    }
}
