import { useState, type FormEvent } from "react";

import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { askQuestion, transcriptDocument, type AskOutcome } from "@/lib/api";

type AskPanelProps = {
  onAsked: () => void;
  mobile?: boolean;
};

export function AskPanel({ onAsked, mobile = false }: AskPanelProps) {
  const [question, setQuestion] = useState("");
  const [busy, setBusy] = useState(false);
  const [outcome, setOutcome] = useState<AskOutcome | null>(null);
  const [mode, setMode] = useState<"ask" | "transcript">("ask");
  const [error, setError] = useState<string | null>(null);

  async function handleAsk(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError(null);
    setOutcome(null);
    setMode("ask");
    try {
      const result = await askQuestion(question.trim());
      setOutcome(result);
      onAsked();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Falha ao perguntar.");
    } finally {
      setBusy(false);
    }
  }

  async function handleTranscript() {
    setBusy(true);
    setError(null);
    setOutcome(null);
    setMode("transcript");
    try {
      const result = await transcriptDocument();
      setOutcome(result);
      onAsked();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Falha ao transcrever.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <Card
      className={
        mobile
          ? "min-w-0 overflow-hidden rounded-xl border border-border shadow-none"
          : "h-full min-w-0 overflow-hidden rounded-none border border-border shadow-none sm:rounded-lg"
      }
    >
      <CardHeader>
        <CardTitle className="text-base font-semibold sm:text-lg">
          {mobile ? "Fazer pergunta" : "Pergunta"}
        </CardTitle>
        <CardDescription>
          {mobile
            ? "Com o documento na mesa, pergunte o que quiser saber."
            : "A resposta só sai com citação no trecho."}
        </CardDescription>
      </CardHeader>
      <CardContent className="min-w-0 space-y-4">
        <form className="space-y-4" onSubmit={handleAsk}>
          <div className="space-y-2">
            <Label htmlFor="question">O que você quer saber?</Label>
            <Textarea
              id="question"
              value={question}
              onChange={(e) => setQuestion(e.target.value)}
              required
              maxLength={4000}
              placeholder="Do que se trata?"
              className="min-h-28 sm:min-h-36"
            />
          </div>
          <Button type="submit" disabled={busy} className={mobile ? "w-full" : "w-full sm:w-auto"}>
            Perguntar
          </Button>
        </form>

        <div className="space-y-2 border-t border-border pt-4">
          <p className="text-sm font-semibold">Transcrição</p>
          <p className="text-sm text-muted-foreground">
            Separado da pergunta: devolve o texto completo do documento mais recente.
          </p>
          <Button
            type="button"
            variant="outline"
            disabled={busy}
            className={mobile ? "w-full" : "w-full sm:w-auto"}
            onClick={handleTranscript}
          >
            Transcrever tudo
          </Button>
        </div>

        {error ? <p className="break-words text-sm text-foreground">{error}</p> : null}

        {outcome ? (
          <div className="min-w-0 space-y-3 border-t border-border pt-4">
            <div className="flex flex-wrap items-center gap-2">
              <h3 className="text-base font-semibold">
                {outcome.status === "ANSWERED"
                  ? mode === "transcript"
                    ? "Transcrição"
                    : "Resposta"
                  : outcome.status === "NO_SOURCE"
                    ? "Fora do PDF"
                    : outcome.status}
              </h3>
              {outcome.provider ? <Badge variant="outline">{outcome.provider}</Badge> : null}
            </div>

            {outcome.status === "ANSWERED" ? (
              <>
                <p
                  className={
                    mode === "transcript"
                      ? "max-h-80 overflow-y-auto break-words whitespace-pre-wrap rounded-md border border-border bg-secondary/40 p-3 text-sm leading-relaxed"
                      : "break-words whitespace-pre-wrap text-sm leading-relaxed"
                  }
                >
                  {outcome.answer}
                </p>
                {mode === "ask" ? (
                  <ul className="space-y-3">
                    {(outcome.citations || []).map((item) => (
                      <li
                        key={item.chunkId}
                        className="break-words border-t border-border pt-3 text-sm text-muted-foreground"
                      >
                        <strong className="mb-1 block font-semibold text-foreground">
                          {item.documentTitle}
                        </strong>
                        {item.excerpt}
                      </li>
                    ))}
                  </ul>
                ) : null}
              </>
            ) : (
              <p className="break-words text-sm text-muted-foreground">
                {outcome.message || outcome.reason || "Sem detalhes."}
              </p>
            )}
          </div>
        ) : null}
      </CardContent>
    </Card>
  );
}
