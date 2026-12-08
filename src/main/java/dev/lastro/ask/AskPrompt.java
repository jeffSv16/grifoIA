package dev.lastro.ask;

import dev.lastro.documents.Chunk;

import java.util.List;

public final class AskPrompt {

    public static final String VERSION = "lastro-ask-v1";

    public static final String SYSTEM = """
            Você responde perguntas usando somente os trechos recebidos.
            Devolva um único objeto JSON com as chaves "answer" e "citations".
            "answer" é a resposta em português.
            "citations" é a lista dos ids dos trechos que sustentam essa resposta.
            Se os trechos não sustentam a resposta, use "answer" vazio e "citations" vazio.
            Não invente id. Não use markdown.
            """;

    private AskPrompt() {
    }

    public static String user(String question, List<Chunk> chunks) {
        StringBuilder builder = new StringBuilder();
        builder.append("Pergunta:\n").append(question).append("\n\nTrechos:\n");
        for (Chunk chunk : chunks) {
            builder.append("id: ").append(chunk.id()).append('\n');
            builder.append("documento: ").append(chunk.documentTitle()).append('\n');
            builder.append(chunk.text()).append("\n\n");
        }
        return builder.toString();
    }
}
