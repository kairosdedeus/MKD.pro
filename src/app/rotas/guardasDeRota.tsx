import type { ReactNode } from "react";
import { Navigate } from "react-router-dom";
import { IndicadorCarregamento } from "@/components/shared/IndicadorCarregamento";
import { useTeams as usarEquipes } from "@/hooks/useTeams";
import {
  isAnyLeader as ehAlgumaLideranca,
  isGerencial as ehGerencial,
  isMember as ehMembro,
} from "@/lib/permissions";
import { useAuthStore as usarArmazenamentoAutenticacao } from "@/stores/authStore";
import type { TeamTypeCode as CodigoTipoEquipe } from "@/types";

interface PropriedadesRotaProtegida {
  children: ReactNode;
}

export function CarregadorPagina() {
  return (
    <div className="flex h-full min-h-[300px] items-center justify-center">
      <IndicadorCarregamento />
    </div>
  );
}

export function CarregadorRotas() {
  return (
    <div className="flex h-screen items-center justify-center bg-background">
      <IndicadorCarregamento />
    </div>
  );
}

function RedirecionarAcessoNegado() {
  return <Navigate to="/acesso-negado" replace />;
}

export function RotaGerencialProtegida({ children }: PropriedadesRotaProtegida) {
  const { profiles: perfis } = usarArmazenamentoAutenticacao();

  return ehGerencial(perfis) ? <>{children}</> : <RedirecionarAcessoNegado />;
}

export function RotaUsuariosProtegida({ children }: PropriedadesRotaProtegida) {
  const { profiles: perfis } = usarArmazenamentoAutenticacao();

  return ehAlgumaLideranca(perfis) ? (
    <>{children}</>
  ) : (
    <RedirecionarAcessoNegado />
  );
}

export function RotaMusicasProtegida({ children }: PropriedadesRotaProtegida) {
  const { user: usuario, profiles: perfis } = usarArmazenamentoAutenticacao();
  const { teams: equipes, loading: carregando } = usarEquipes();

  if (carregando) return <CarregadorPagina />;

  const participaDoLouvor = equipes.some(
    (equipe) =>
      equipe.team_type?.codigo === "louvor" &&
      equipe.members?.some((membro) => membro.user_id === usuario?.id),
  );

  const permitido =
    ehGerencial(perfis) || (ehMembro(perfis, "louvor") && participaDoLouvor);

  return permitido ? <>{children}</> : <RedirecionarAcessoNegado />;
}

interface PropriedadesRotaMinisterioProtegida extends PropriedadesRotaProtegida {
  tipoEquipe: CodigoTipoEquipe;
}

export function RotaMinisterioProtegida({
  tipoEquipe,
  children,
}: PropriedadesRotaMinisterioProtegida) {
  const { user: usuario, profiles: perfis } = usarArmazenamentoAutenticacao();
  const { teams: equipes, loading: carregando } = usarEquipes();

  if (carregando) return <CarregadorPagina />;

  const participaDaEquipe = equipes.some(
    (equipe) =>
      equipe.team_type?.codigo === tipoEquipe &&
      equipe.members?.some((membro) => membro.user_id === usuario?.id),
  );

  const permitido =
    ehGerencial(perfis) || (ehMembro(perfis, tipoEquipe) && participaDaEquipe);

  return permitido ? <>{children}</> : <RedirecionarAcessoNegado />;
}
