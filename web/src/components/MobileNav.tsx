import { FileText, History, MessageSquareText, Gauge } from "lucide-react";

import { cn } from "@/lib/utils";

export type MobileSection = "documento" | "pergunta" | "historico" | "uso";

const items: { id: MobileSection; label: string; icon: typeof FileText }[] = [
  { id: "documento", label: "Documento", icon: FileText },
  { id: "pergunta", label: "Pergunta", icon: MessageSquareText },
  { id: "historico", label: "Histórico", icon: History },
  { id: "uso", label: "Uso", icon: Gauge },
];

type MobileNavProps = {
  value: MobileSection;
  onChange: (value: MobileSection) => void;
};

export function MobileNav({ value, onChange }: MobileNavProps) {
  return (
    <nav
      className="fixed inset-x-0 bottom-0 z-20 border-t border-border bg-background/95 pb-[env(safe-area-inset-bottom)] backdrop-blur-sm md:hidden"
      aria-label="Navegação"
    >
      <ul className="mx-auto grid max-w-lg grid-cols-4">
        {items.map((item) => {
          const Icon = item.icon;
          const active = value === item.id;
          return (
            <li key={item.id}>
              <button
                type="button"
                onClick={() => onChange(item.id)}
                className={cn(
                  "flex w-full flex-col items-center gap-1 px-1 py-2.5 text-[11px] font-semibold transition-colors",
                  active ? "text-foreground" : "text-muted-foreground"
                )}
                aria-current={active ? "page" : undefined}
              >
                <Icon className={cn("h-5 w-5", active ? "stroke-[2.25]" : "stroke-2")} aria-hidden />
                <span>{item.label}</span>
              </button>
            </li>
          );
        })}
      </ul>
    </nav>
  );
}
