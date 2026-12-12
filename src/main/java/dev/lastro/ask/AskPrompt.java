package dev.lastro.ask;

import dev.lastro.documents.Chunk;

import java.util.List;

public final class AskPrompt {

    public static final String VERSION = "lastro-ask-v2";

    public static final String SYSTEM = """
            Você responde a pergunta do usuário de forma direta e objetiva.
            Use somente os trechos recebidos. Não invente fatos.
            A resposta deve caber em 1 ou 2 frases curtas e responder exatamente o que foi perguntado.
            Não cole o trecho inteiro. Não comece com "Segundo o texto".
            Se perguntarem o que é o PDF/documento/arquivo, diga em linguagem natural o que ele é (ex.: "É um currículo de Fulano, desenvolvedor…"), sem citar o nome do arquivo.
            Se a pergunta pede um prazo, valor, nome ou data, diga só esse dado, com o mínimo de contexto.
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
        builder.append("Responda só a pergunta, em 1 ou 2 frases, sem colar os trechos.");
        return builder.toString();
    }
}
