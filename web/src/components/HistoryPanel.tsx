import { useEffect, useState } from "react";

import { Badge } from "@/components/ui/badge";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { fetchAskHistory, type AskHistoryEntry } from "@/lib/api";

type HistoryPanelProps = {
  refreshKey: number;
};

export function HistoryPanel({ refreshKey }: HistoryPanelProps) {
  const [entries, setEntries] = useState<AskHistoryEntry[]>([]);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let alive = true;
    fetchAskHistory()
      .then((items) => {
        if (alive) {
          setEntries(items);
          setError(null);
        }
      })
      .catch((err: unknown) => {
        if (alive) setError(err instanceof Error ? err.message : "Falha ao ler histórico.");
      });
    return () => {
      alive = false;
    };
  }, [refreshKey]);

  return (
    <Card className="rounded-none border border-border shadow-none sm:rounded-lg">
      <CardHeader className="pb-3">
        <CardTitle className="text-lg font-semibold">Histórico</CardTitle>
        <CardDescription>Perguntas feitas nesta mesa, na ordem mais recente.</CardDescription>
      </CardHeader>
      <CardContent className="space-y-4">
        {error ? <p className="text-sm text-foreground">{error}</p> : null}
        {entries.length === 0 && !error ? (
          <p className="text-sm text-muted-foreground">Nenhuma pergunta ainda.</p>
        ) : null}
        <ul className="space-y-4">
          {entries.map((entry, index) => (
            <li key={`${entry.at}-${index}`} className="border-t border-border pt-4 first:border-t-0 first:pt-0">
              <div className="mb-2 flex flex-wrap items-center gap-2">
                <Badge variant="outline">{entry.status}</Badge>
                {entry.provider ? <Badge variant="outline">{entry.provider}</Badge> : null}
                <span className="text-xs text-muted-foreground">{formatWhen(entry.at)}</span>
              </div>
              <p className="text-sm font-medium">{entry.question}</p>
              {entry.status === "ANSWERED" && entry.answer ? (
                <p className="mt-2 whitespace-pre-wrap text-sm text-muted-foreground">{entry.answer}</p>
              ) : entry.message || entry.reason ? (
                <p className="mt-2 text-sm text-muted-foreground">{entry.message || entry.reason}</p>
              ) : null}
            </li>
          ))}
        </ul>
      </CardContent>
    </Card>
  );
}

function formatWhen(value: string) {
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value;
  return date.toLocaleString("pt-BR", { timeZone: "America/Sao_Paulo" });
}
