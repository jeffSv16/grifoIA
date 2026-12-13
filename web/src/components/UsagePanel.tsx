import { useEffect, useState } from "react";

import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { fetchUsage, type UsageReport } from "@/lib/api";

type UsagePanelProps = {
  refreshKey: number;
  mobile?: boolean;
};

export function UsagePanel({ refreshKey, mobile = false }: UsagePanelProps) {
  const [report, setReport] = useState<UsageReport | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let alive = true;
    fetchUsage()
      .then((data) => {
        if (alive) {
          setReport(data);
          setError(null);
        }
      })
      .catch((err: unknown) => {
        if (alive) setError(err instanceof Error ? err.message : "Falha ao ler uso.");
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
        <CardTitle className="text-base font-semibold sm:text-lg">Uso</CardTitle>
        <CardDescription>
          {mobile ? "Quanto já foi gasto neste mês." : "Tokens do mês e teto configurado."}
        </CardDescription>
      </CardHeader>
      <CardContent className="min-w-0 space-y-4">
        {error ? <p className="break-words text-sm text-foreground">{error}</p> : null}
        {report ? (
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
            <Stat label="Usados" value={String(report.usedTokens)} />
            <Stat
              label="Teto"
              value={report.tokenCeiling > 0 ? String(report.tokenCeiling) : "desligado"}
            />
            <Stat
              label="Restantes"
              value={report.remainingTokens == null ? "—" : String(report.remainingTokens)}
            />
          </div>
        ) : !error ? (
          <p className="text-sm text-muted-foreground">Carregando…</p>
        ) : null}
      </CardContent>
    </Card>
  );
}

function Stat({ label, value }: { label: string; value: string }) {
  return (
    <div className="min-w-0 border border-border bg-secondary px-3 py-3 sm:px-4">
      <p className="text-xs font-medium tracking-wide text-muted-foreground uppercase">{label}</p>
      <p className="mt-1 truncate text-xl font-semibold tracking-tight sm:text-2xl">{value}</p>
    </div>
  );
}
