import { QueryClientProvider } from "@tanstack/react-query";
import type { ReactNode } from "react";
import { clienteConsulta } from "@/app/configuracao/clienteConsulta";
import { LimiteDeErro } from "@/app/provedores/LimiteDeErro";

interface PropriedadesProvedorAplicacao {
  children: ReactNode;
}

export function ProvedorAplicacao({
  children,
}: PropriedadesProvedorAplicacao) {
  return (
    <LimiteDeErro>
      <QueryClientProvider client={clienteConsulta}>{children}</QueryClientProvider>
    </LimiteDeErro>
  );
}
