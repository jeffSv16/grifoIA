import { useEffect, useState } from "react";

import { AskPanel } from "@/components/AskPanel";
import { BrandMark } from "@/components/BrandMark";
import { DocumentPanel } from "@/components/DocumentPanel";
import { HistoryPanel } from "@/components/HistoryPanel";
import { MobileNav, type MobileSection } from "@/components/MobileNav";
import { UsagePanel } from "@/components/UsagePanel";
import { Badge } from "@/components/ui/badge";
import { fetchHealth } from "@/lib/api";

export default function App() {
  const [provider, setProvider] = useState<string>();
  const [usageKey, setUsageKey] = useState(0);
  const [section, setSection] = useState<MobileSection>("documento");

  useEffect(() => {
    fetchHealth()
      .then((health) => setProvider(health.provider))
      .catch(() => setProvider(undefined));
  }, []);

  function bumpUsage() {
    setUsageKey((value) => value + 1);
  }

  function afterSaved() {
    bumpUsage();
    setSection("pergunta");
  }

  function afterAsked() {
    bumpUsage();
  }

  return (
    <div className="min-h-dvh bg-background text-foreground">
      <header className="sticky top-0 z-10 border-b border-border bg-background/95 backdrop-blur-sm">
        <div className="mx-auto flex w-full max-w-6xl items-center justify-between gap-3 px-3 py-3 sm:gap-4 sm:px-6 sm:py-4">
          <div className="flex min-w-0 items-center gap-2.5 sm:gap-3">
            <BrandMark className="h-8 w-8 shrink-0 sm:h-10 sm:w-10" />
            <div className="min-w-0">
              <h1 className="truncate text-lg font-bold tracking-tight sm:text-2xl">Grifo</h1>
              <p className="truncate text-xs text-muted-foreground md:hidden">{mobileHint(section)}</p>
              <p className="hidden truncate text-sm text-muted-foreground md:block">
                Mesa de documentos
              </p>
            </div>
          </div>
          {provider ? (
            <Badge variant="outline" className="shrink-0 max-w-[40%] truncate">
              {provider}
            </Badge>
          ) : null}
        </div>
      </header>

      {/* Mobile: uma seção por vez + barra inferior */}
      <main className="mx-auto w-full max-w-lg px-3 pb-[calc(4.5rem+env(safe-area-inset-bottom))] pt-3 md:hidden">
        {section === "documento" ? (
          <DocumentPanel onSaved={afterSaved} refreshKey={usageKey} mobile />
        ) : null}
        {section === "pergunta" ? (
          <AskPanel onAsked={afterAsked} mobile />
        ) : null}
        {section === "historico" ? <HistoryPanel refreshKey={usageKey} mobile /> : null}
        {section === "uso" ? <UsagePanel refreshKey={usageKey} mobile /> : null}
      </main>

      <MobileNav value={section} onChange={setSection} />

      {/* Desktop: mesa em grade */}
      <main className="mx-auto hidden w-full max-w-6xl grid-cols-2 gap-6 px-6 py-6 md:grid">
        <DocumentPanel onSaved={bumpUsage} refreshKey={usageKey} />
        <AskPanel onAsked={bumpUsage} />
        <div className="col-span-2">
          <HistoryPanel refreshKey={usageKey} />
        </div>
        <div className="col-span-2">
          <UsagePanel refreshKey={usageKey} />
        </div>
      </main>
    </div>
  );
}

function mobileHint(section: MobileSection) {
  switch (section) {
    case "documento":
      return "1. Envie o arquivo";
    case "pergunta":
      return "2. Pergunte sobre ele";
    case "historico":
      return "Suas perguntas";
    case "uso":
      return "Tokens do mês";
  }
}
