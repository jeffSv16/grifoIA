import { useEffect, useState } from "react";

import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { fetchUsage, type UsageReport } from "@/lib/api";

type UsagePanelProps = {
  refreshKey: number;
};

export function UsagePanel({ refreshKey }: UsagePanelProps) {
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
    <Card>
      <CardHeader>
        <CardTitle>Uso</CardTitle>
        <CardDescription>Tokens do mês e teto configurado.</CardDescription>
      </CardHeader>
      <CardContent className="space-y-4">
        {error ? <p className="text-sm text-[#8a3b16]">{error}</p> : null}
        {report ? (
          <>
            <div className="grid gap-3 sm:grid-cols-3">
              <Stat label="Usados" value={String(report.usedTokens)} />
              <Stat
                label="Teto"
                value={report.tokenCeiling > 0 ? String(report.tokenCeiling) : "desligado"}
              />
              <Stat
                label="Restantes"
                value={
                  report.remainingTokens == null ? "—" : String(report.remainingTokens)
                }
              />
            </div>
            <p className="text-sm text-muted-foreground">
              {report.tokenCeiling > 0
                ? `${report.usedTokens} / ${report.tokenCeiling} tokens no mês`
                : `${report.usedTokens} tokens no mês (teto desligado)`}
            </p>
          </>
        ) : !error ? (
          <p className="text-sm text-muted-foreground">Carregando…</p>
        ) : null}
      </CardContent>
    </Card>
  );
}

function Stat({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-lg bg-muted/60 px-4 py-3">
      <p className="text-xs font-medium tracking-wide text-muted-foreground uppercase">{label}</p>
      <p className="font-display mt-1 text-2xl font-medium">{value}</p>
    </div>
  );
}
