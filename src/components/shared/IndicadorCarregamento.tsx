import { Loader2 } from "lucide-react";
import { cn } from "@/lib/utils";

interface PropriedadesIndicadorCarregamento {
  className?: string;
  tamanho?: "pequeno" | "medio" | "grande";
}

export function IndicadorCarregamento({
  className,
  tamanho = "medio",
}: PropriedadesIndicadorCarregamento) {
  const classesPorTamanho = {
    pequeno: "h-4 w-4",
    medio: "h-8 w-8",
    grande: "h-12 w-12",
  };

  return (
    <div className="flex items-center justify-center p-8">
      <Loader2
        className={cn(
          "animate-spin text-primary",
          classesPorTamanho[tamanho],
          className,
        )}
      />
    </div>
  );
}
