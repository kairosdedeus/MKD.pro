import { IndicadorCarregamento } from "@/components/shared/IndicadorCarregamento";

interface PropriedadesCarregadorLegado {
  className?: string;
  size?: "sm" | "md" | "lg";
}

const TAMANHOS_LEGADOS = {
  sm: "pequeno",
  md: "medio",
  lg: "grande",
} as const;

/** @deprecated Use `IndicadorCarregamento` nos módulos novos. */
export function LoadingSpinner({
  className,
  size = "md",
}: PropriedadesCarregadorLegado) {
  return (
    <IndicadorCarregamento
      className={className}
      tamanho={TAMANHOS_LEGADOS[size]}
    />
  );
}
