import type { LucideIcon } from "lucide-react";
import { Button as Botao } from "@/components/ui/button";

interface PropriedadesEstadoVazio {
  icone: LucideIcon;
  titulo: string;
  descricao?: string;
  acao?: {
    rotulo: string;
    aoClicar: () => void;
  };
}

export function EstadoVazio({
  icone: Icone,
  titulo,
  descricao,
  acao,
}: PropriedadesEstadoVazio) {
  return (
    <div className="flex flex-col items-center justify-center px-4 py-12 text-center">
      <div className="mb-4 rounded-full bg-muted p-6">
        <Icone className="h-12 w-12 text-muted-foreground" />
      </div>
      <h3 className="mb-2 text-lg font-semibold">{titulo}</h3>
      {descricao && (
        <p className="mb-6 max-w-sm text-sm text-muted-foreground">
          {descricao}
        </p>
      )}
      {acao && <Botao onClick={acao.aoClicar}>{acao.rotulo}</Botao>}
    </div>
  );
}
