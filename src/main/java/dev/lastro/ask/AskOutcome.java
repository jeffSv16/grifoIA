package dev.lastro.ask;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record AskOutcome(
        AskStatus status,
        String answer,
        List<CitationView> citations,
        String provider,
        String promptVersion,
        String reason,
        String message
) {

    public static AskOutcome answered(String answer, List<CitationView> citations, String provider) {
        return new AskOutcome(AskStatus.ANSWERED, answer, citations, provider, AskPrompt.VERSION, null, null);
    }

    public static AskOutcome noSource() {
        return noSource(false);
    }

    public static AskOutcome noSource(boolean hasDocument) {
        return new AskOutcome(
                AskStatus.NO_SOURCE,
                null,
                null,
                null,
                AskPrompt.VERSION,
                "NO_SOURCE",
                hasDocument
                        ? "Essa pergunta não faz sentido com o PDF."
                        : "Não tem documento na mesa pra responder."
        );
    }

    public static AskOutcome rejected(String reason, String provider) {
        return new AskOutcome(AskStatus.REJECTED, null, null, provider, AskPrompt.VERSION, reason, message(reason));
    }

    public static AskOutcome costCeiling(long usedTokens, long tokenCeiling) {
        return new AskOutcome(
                AskStatus.COST_CEILING,
                null,
                null,
                null,
                AskPrompt.VERSION,
                "COST_CEILING",
                "O teto de " + tokenCeiling + " tokens do mês já foi atingido (" + usedTokens + " usados)."
        );
    }

    private static String message(String reason) {
        return switch (reason) {
            case "MISSING_CITATION" -> "A resposta veio sem citação e foi recusada.";
            case "CITATION_NOT_IN_CONTEXT" -> "A resposta citou um trecho que não estava no contexto e foi recusada.";
            case "EMPTY_ANSWER" -> "A resposta veio vazia e foi recusada.";
            case "UNREADABLE" -> "A resposta do modelo não veio no JSON esperado e foi recusada.";
            case "UNGROUNDED" -> "A resposta inventou algo que não está no documento e foi recusada.";
            case "TOO_LONG" -> "A resposta veio longa demais, como se fosse o PDF inteiro, e foi recusada.";
            case "COST_CEILING" -> "O teto de tokens do mês já foi atingido.";
            default -> "A resposta foi recusada.";
        };
    }
}
