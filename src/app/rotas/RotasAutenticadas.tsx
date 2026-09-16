import { Suspense } from "react";
import { Navigate, Route, Routes } from "react-router-dom";
import { LayoutPainel } from "@/app/componentes/LayoutPainel";
import {
  CarregadorPagina,
  RotaGerencialProtegida,
  RotaMinisterioProtegida,
  RotaMusicasProtegida,
  RotaUsuariosProtegida,
} from "@/app/rotas/guardasDeRota";
import {
  PaginaAcessoNegado,
  PaginaAudicoesLouvor,
  PaginaEquipes,
  PaginaGerencialAudicoes,
  PaginaMusicas,
  PaginaTesteConexao,
  PaginaUsuarios,
  PainelCelulas,
  PainelDanca,
  PainelGerencial,
  PainelLouvor,
  PainelMidia,
  PainelObreiros,
  PainelRedeCriancas,
} from "@/app/rotas/paginasCarregadas";
import { useTeams as usarEquipes } from "@/hooks/useTeams";
import {
  isGerencial as ehGerencial,
  isMember as ehMembro,
} from "@/lib/permissions";
import { TEAM_TYPE_ROUTES as ROTAS_TIPOS_EQUIPE } from "@/lib/team-flow";
import { useAuthStore as usarArmazenamentoAutenticacao } from "@/stores/authStore";

function RedirecionamentoPadrao() {
  const { user: usuario, profiles: perfis } = usarArmazenamentoAutenticacao();
  const { teams: equipes, loading: carregando } = usarEquipes();

  if (ehGerencial(perfis)) return <Navigate to="/gerencial" replace />;
  if (carregando) return <CarregadorPagina />;

  const primeiraEquipePermitida = equipes.find(
    (equipe) =>
      equipe.team_type?.codigo &&
      ehMembro(perfis, equipe.team_type.codigo) &&
      equipe.members?.some((membro) => membro.user_id === usuario?.id),
  );

  const rota = primeiraEquipePermitida?.team_type?.codigo
    ? ROTAS_TIPOS_EQUIPE[primeiraEquipePermitida.team_type.codigo]
    : null;

  return <Navigate to={rota || "/acesso-negado"} replace />;
}

export function RotasAutenticadas() {
  return (
    <Routes>
      <Route path="/" element={<Navigate to="/app" replace />} />
      <Route path="/login" element={<Navigate to="/app" replace />} />
      <Route path="/audicoes-louvor" element={<PaginaAudicoesLouvor />} />
      <Route path="/" element={<LayoutPainel />}>
        <Route path="app" element={<RedirecionamentoPadrao />} />
        <Route
          path="gerencial"
          element={
            <RotaGerencialProtegida>
              <Suspense fallback={<CarregadorPagina />}>
                <PainelGerencial />
              </Suspense>
            </RotaGerencialProtegida>
          }
        />
        <Route
          path="gerencial/equipes"
          element={
            <RotaGerencialProtegida>
              <Suspense fallback={<CarregadorPagina />}>
                <PaginaEquipes />
              </Suspense>
            </RotaGerencialProtegida>
          }
        />
        <Route
          path="gerencial/usuarios"
          element={
            <RotaUsuariosProtegida>
              <Suspense fallback={<CarregadorPagina />}>
                <PaginaUsuarios />
              </Suspense>
            </RotaUsuariosProtegida>
          }
        />
        <Route
          path="gerencial/musicas"
          element={
            <RotaMusicasProtegida>
              <Suspense fallback={<CarregadorPagina />}>
                <PaginaMusicas />
              </Suspense>
            </RotaMusicasProtegida>
          }
        />
        <Route
          path="gerencial/audicoes"
          element={
            <RotaGerencialProtegida>
              <Suspense fallback={<CarregadorPagina />}>
                <PaginaGerencialAudicoes />
              </Suspense>
            </RotaGerencialProtegida>
          }
        />
        <Route
          path="musicas"
          element={
            <RotaMusicasProtegida>
              <Suspense fallback={<CarregadorPagina />}>
                <PaginaMusicas />
              </Suspense>
            </RotaMusicasProtegida>
          }
        />
        <Route
          path="louvor"
          element={
            <RotaMinisterioProtegida tipoEquipe="louvor">
              <Suspense fallback={<CarregadorPagina />}>
                <PainelLouvor />
              </Suspense>
            </RotaMinisterioProtegida>
          }
        />
        <Route
          path="danca"
          element={
            <RotaMinisterioProtegida tipoEquipe="danca">
              <Suspense fallback={<CarregadorPagina />}>
                <PainelDanca />
              </Suspense>
            </RotaMinisterioProtegida>
          }
        />
        <Route
          path="midia"
          element={
            <RotaMinisterioProtegida tipoEquipe="midia">
              <Suspense fallback={<CarregadorPagina />}>
                <PainelMidia />
              </Suspense>
            </RotaMinisterioProtegida>
          }
        />
        <Route
          path="obreiros"
          element={
            <RotaMinisterioProtegida tipoEquipe="obreiros">
              <Suspense fallback={<CarregadorPagina />}>
                <PainelObreiros />
              </Suspense>
            </RotaMinisterioProtegida>
          }
        />
        <Route
          path="rede-criancas"
          element={
            <RotaMinisterioProtegida tipoEquipe="rede_criancas">
              <Suspense fallback={<CarregadorPagina />}>
                <PainelRedeCriancas />
              </Suspense>
            </RotaMinisterioProtegida>
          }
        />
        <Route
          path="celulas"
          element={
            <RotaMinisterioProtegida tipoEquipe="celula">
              <Suspense fallback={<CarregadorPagina />}>
                <PainelCelulas />
              </Suspense>
            </RotaMinisterioProtegida>
          }
        />
        <Route
          path="acesso-negado"
          element={
            <Suspense fallback={<CarregadorPagina />}>
              <PaginaAcessoNegado />
            </Suspense>
          }
        />
        <Route
          path="test-connection"
          element={
            <RotaGerencialProtegida>
              <Suspense fallback={<CarregadorPagina />}>
                <PaginaTesteConexao />
              </Suspense>
            </RotaGerencialProtegida>
          }
        />
      </Route>
      <Route path="*" element={<Navigate to="/app" replace />} />
    </Routes>
  );
}
