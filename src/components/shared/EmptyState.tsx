import type { LucideIcon } from "lucide-react";
import { EstadoVazio } from "@/components/shared/EstadoVazio";

interface PropriedadesEstadoVazioLegado {
  icon: LucideIcon;
  title: string;
  description?: string;
  action?: {
    label: string;
    onClick: () => void;
  };
}

/** @deprecated Use `EstadoVazio` nos módulos novos. */
export function EmptyState({
  icon,
  title,
  description,
  action,
}: PropriedadesEstadoVazioLegado) {
  return (
    <EstadoVazio
      icone={icon}
      titulo={title}
      descricao={description}
      acao={
        action
          ? { rotulo: action.label, aoClicar: action.onClick }
          : undefined
      }
    />
  );
}
