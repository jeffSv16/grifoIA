import { AnimatePresence, motion } from "framer-motion";
import { ArrowLeft, FileText, MessageSquareText, Activity } from "lucide-react";
import type { ReactNode } from "react";

import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";

export type DeskView = "documento" | "pergunta" | "uso";

const NAV: { id: DeskView; label: string; icon: typeof FileText }[] = [
  { id: "documento", label: "Documento", icon: FileText },
  { id: "pergunta", label: "Pergunta", icon: MessageSquareText },
  { id: "uso", label: "Uso", icon: Activity },
];

type DeskShellProps = {
  view: DeskView;
  onViewChange: (view: DeskView) => void;
  onBack: () => void;
  provider?: string;
  children: ReactNode;
};

export function DeskShell({ view, onViewChange, onBack, provider, children }: DeskShellProps) {
  return (
    <div className="mx-auto flex min-h-screen w-full max-w-5xl flex-col px-6 pb-16 pt-6 md:px-12">
      <header className="sticky top-0 z-20 -mx-6 mb-8 border-b border-border/70 bg-[#eef3f0cc] px-6 py-4 backdrop-blur-md md:-mx-12 md:px-12">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <Button variant="ghost" size="icon" onClick={onBack} aria-label="Voltar">
              <ArrowLeft className="h-4 w-4" />
            </Button>
            <div>
              <p className="font-display text-2xl font-bold tracking-tight">Grifo</p>
              <p className="text-xs text-muted-foreground">mesa ativa</p>
            </div>
          </div>
          {provider ? <Badge variant="outline">{provider}</Badge> : null}
        </div>

        <nav className="mt-4 flex gap-2 overflow-x-auto pb-1">
          {NAV.map((item) => {
            const Icon = item.icon;
            const active = view === item.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => onViewChange(item.id)}
                className={cn(
                  "inline-flex items-center gap-2 rounded-md px-4 py-2 text-sm font-semibold transition-all",
                  active
                    ? "bg-foreground text-background"
                    : "bg-muted/70 text-muted-foreground hover:bg-muted hover:text-foreground"
                )}
              >
                <Icon className="h-4 w-4" />
                {item.label}
              </button>
            );
          })}
        </nav>
      </header>

      <AnimatePresence mode="wait">
        <motion.div
          key={view}
          initial={{ opacity: 0, y: 18 }}
          animate={{ opacity: 1, y: 0 }}
          exit={{ opacity: 0, y: -12 }}
          transition={{ duration: 0.28, ease: "easeOut" }}
        >
          {children}
        </motion.div>
      </AnimatePresence>
    </div>
  );
}
