import { Header as CabecalhoLegado } from "@/components/layouts/Header";

/**
 * Ponto de entrada em português para a nova arquitetura.
 * O conteúdo legado de `Header` será migrado sem alterar seu contrato visual.
 */
export function Cabecalho() {
  return <CabecalhoLegado />;
}
