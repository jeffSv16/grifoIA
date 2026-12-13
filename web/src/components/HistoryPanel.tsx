import { useEffect, useState } from "react";

import { Badge } from "@/components/ui/badge";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { fetchAskHistory, type AskHistoryEntry } from "@/lib/api";

type HistoryPanelProps = {
  refreshKey: number;
  mobile?: boolean;
};

export function HistoryPanel({ refreshKey, mobile = false }: HistoryPanelProps) {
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
    <Card
      className={
        mobile
          ? "min-w-0 overflow-hidden rounded-xl border border-border shadow-none"
          : "min-w-0 overflow-hidden rounded-none border border-border shadow-none sm:rounded-lg"
      }
    >
      <CardHeader className="pb-3">
        <CardTitle className="text-base font-semibold sm:text-lg">Histórico</CardTitle>
        <CardDescription>
          {mobile
            ? "O que você já perguntou, do mais recente."
            : "Perguntas feitas nesta mesa, na ordem mais recente."}
        </CardDescription>
      </CardHeader>
      <CardContent className="min-w-0 space-y-4">
        {error ? <p className="break-words text-sm text-foreground">{error}</p> : null}
        {entries.length === 0 && !error ? (
          <p className="text-sm text-muted-foreground">Nenhuma pergunta ainda.</p>
        ) : null}
        <ul className="space-y-4">
          {entries.map((entry, index) => (
            <li
              key={`${entry.at}-${index}`}
              className="min-w-0 border-t border-border pt-4 first:border-t-0 first:pt-0"
            >
              <div className="mb-2 flex flex-wrap items-center gap-2">
                <Badge variant="outline">{entry.status}</Badge>
                {entry.provider ? <Badge variant="outline">{entry.provider}</Badge> : null}
                <span className="text-xs text-muted-foreground">{formatWhen(entry.at)}</span>
              </div>
              <p className="break-words text-sm font-medium">{entry.question}</p>
              {entry.status === "ANSWERED" && entry.answer ? (
                <p className="mt-2 break-words whitespace-pre-wrap text-sm text-muted-foreground">
                  {entry.answer}
                </p>
              ) : entry.message || entry.reason ? (
                <p className="mt-2 break-words text-sm text-muted-foreground">
                  {entry.message || entry.reason}
                </p>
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
