import { Outlet, useLocation } from "react-router-dom";
import { Cabecalho } from "@/components/layouts/Cabecalho";
import { BarraLateral } from "@/components/layouts/BarraLateral";
import { NavegacaoCaminho } from "@/components/shared/NavegacaoCaminho";

const ROTAS_SEM_NAVEGACAO_ESTRUTURAL = [
  "/louvor",
  "/musicas",
  "/gerencial/musicas",
  "/gerencial/equipes",
  "/gerencial/usuarios",
];

export function LayoutPainel() {
  const { pathname: caminhoAtual } = useLocation();
  const exibeNavegacaoEstrutural = !ROTAS_SEM_NAVEGACAO_ESTRUTURAL.some(
    (rota) => caminhoAtual.startsWith(rota),
  );

  return (
    <div className="flex h-screen overflow-hidden">
      <BarraLateral />
      <div className="flex flex-1 flex-col overflow-hidden">
        <Cabecalho />
        {exibeNavegacaoEstrutural && <NavegacaoCaminho />}
        <main className="main-content flex-1 overflow-y-auto bg-background">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
