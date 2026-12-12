import { useState, type FormEvent } from "react";

import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { askQuestion, type AskOutcome } from "@/lib/api";

type AskPanelProps = {
  onAsked: () => void;
};

export function AskPanel({ onAsked }: AskPanelProps) {
  const [question, setQuestion] = useState("");
  const [busy, setBusy] = useState(false);
  const [outcome, setOutcome] = useState<AskOutcome | null>(null);
  const [error, setError] = useState<string | null>(null);

  async function handleAsk(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError(null);
    setOutcome(null);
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

  return (
    <Card>
      <CardHeader>
        <CardTitle>Pergunta</CardTitle>
        <CardDescription>A API recusa citação inventada.</CardDescription>
      </CardHeader>
      <CardContent className="space-y-5">
        <form className="space-y-4" onSubmit={handleAsk}>
          <div className="space-y-2">
            <Label htmlFor="question">O que você quer saber?</Label>
            <Textarea
              id="question"
              value={question}
              onChange={(e) => setQuestion(e.target.value)}
              required
              maxLength={4000}
              placeholder="Qual é o prazo de pagamento?"
            />
          </div>
          <Button type="submit" disabled={busy}>
            Perguntar
          </Button>
        </form>

        {error ? <p className="text-sm text-[#8a3b16]">{error}</p> : null}

        {outcome ? (
          <div className="space-y-3 border-t border-border pt-4">
            <div className="flex items-center gap-2">
              <h3 className="font-display text-lg font-medium">
                {outcome.status === "ANSWERED" ? "Resposta" : outcome.status}
              </h3>
              {outcome.provider ? <Badge variant="outline">{outcome.provider}</Badge> : null}
            </div>

            {outcome.status === "ANSWERED" ? (
              <>
                <p className="whitespace-pre-wrap text-sm leading-relaxed">{outcome.answer}</p>
                <ul className="space-y-3">
                  {(outcome.citations || []).map((item) => (
                    <li key={item.chunkId} className="border-t border-border pt-3 text-sm text-muted-foreground">
                      <strong className="mb-1 block text-foreground">{item.documentTitle}</strong>
                      {item.excerpt}
                    </li>
                  ))}
                </ul>
              </>
            ) : (
              <p className="text-sm text-muted-foreground">
                {outcome.message || outcome.reason || "Sem detalhes."}
              </p>
            )}
          </div>
        ) : null}
      </CardContent>
    </Card>
  );
}
